package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Duration;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.applicationautoscaling.EnableScalingProps;
import software.amazon.awscdk.services.cloudwatch.Alarm;
import software.amazon.awscdk.services.cloudwatch.ComparisonOperator;
import software.amazon.awscdk.services.cloudwatch.MetricOptions;
import software.amazon.awscdk.services.cloudwatch.TreatMissingData;
import software.amazon.awscdk.services.cloudwatch.actions.SnsAction;
import software.amazon.awscdk.services.ec2.CfnSecurityGroupIngress;
import software.amazon.awscdk.services.ec2.ISecurityGroup;
import software.amazon.awscdk.services.ec2.SubnetSelection;
import software.amazon.awscdk.services.ec2.SubnetType;
import software.amazon.awscdk.services.ecr.IRepository;
import software.amazon.awscdk.services.ecs.AwsLogDriverProps;
import software.amazon.awscdk.services.ecs.Cluster;
import software.amazon.awscdk.services.ecs.ContainerImage;
import software.amazon.awscdk.services.ecs.CpuUtilizationScalingProps;
import software.amazon.awscdk.services.ecs.DeploymentCircuitBreaker;
import software.amazon.awscdk.services.ecs.LogDriver;
import software.amazon.awscdk.services.ecs.MemoryUtilizationScalingProps;
import software.amazon.awscdk.services.ecs.RequestCountScalingProps;
import software.amazon.awscdk.services.ecs.ScalableTaskCount;
import software.amazon.awscdk.services.ecs.Secret;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedFargateService;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedTaskImageOptions;
import software.amazon.awscdk.services.elasticloadbalancingv2.HealthCheck;
import software.amazon.awscdk.services.elasticloadbalancingv2.HttpCodeElb;
import software.amazon.awscdk.services.logs.LogGroup;
import software.amazon.awscdk.services.rds.DatabaseInstance;
import software.amazon.awscdk.services.secretsmanager.ISecret;
import software.amazon.awscdk.services.sns.Topic;
import software.amazon.awscdk.services.sns.subscriptions.EmailSubscription;
import software.constructs.Construct;

import java.util.HashMap;
import java.util.Map;

/**
 * Private Fargate service behind a public ALB with Secrets Manager integration, least-privilege DB SG ingress,
 * auto scaling (CPU, Memory, ALB requests), CloudWatch Alarms, and SNS notifications.
 */
public class AluraServiceStack extends Stack {

    public AluraServiceStack(
            final Construct scope,
            final String id,
            final Cluster cluster,
            final IRepository repository,
            final DatabaseInstance database,
            final ISecret dbSecret,
            final ISecurityGroup dbSecurityGroup,
            final EnvConfig config
    ) {
        this(scope, id, null, cluster, repository, database, dbSecret, dbSecurityGroup, config);
    }

    public AluraServiceStack(
            final Construct scope,
            final String id,
            final StackProps props,
            final Cluster cluster,
            final IRepository repository,
            final DatabaseInstance database,
            final ISecret dbSecret,
            final ISecurityGroup dbSecurityGroup,
            final EnvConfig config
    ) {
        super(scope, id, props);

        Map<String, String> environment = new HashMap<>();
        environment.put(
                "SPRING_DATASOURCE_URL",
                "jdbc:mysql://" + database.getDbInstanceEndpointAddress() + ":3306/alurafoodpedidos?createDatabaseIfNotExist=true&useSSL=true"
        );
        environment.put("SPRING_PROFILES_ACTIVE", config.env());
        environment.put("SERVER_PORT", "8080");
        environment.put("EUREKA_CLIENT_ENABLED", "false");

        Map<String, Secret> secrets = new HashMap<>();
        secrets.put("SPRING_DATASOURCE_USERNAME", Secret.fromSecretsManager(dbSecret, "username"));
        secrets.put("SPRING_DATASOURCE_PASSWORD", Secret.fromSecretsManager(dbSecret, "password"));

        RemovalPolicy logRemovalPolicy = config.removalPolicy() == RemovalPolicy.DESTROY
                ? RemovalPolicy.DESTROY
                : RemovalPolicy.RETAIN;

        LogGroup serviceLogGroup = LogGroup.Builder.create(this, "PedidosMsLogGroup")
                .logGroupName("/ecs/alurafood-pedidos-" + config.env())
                .retention(config.logRetention())
                .removalPolicy(logRemovalPolicy)
                .build();

        ApplicationLoadBalancedFargateService fargateService = ApplicationLoadBalancedFargateService.Builder
                .create(this, "AluraService")
                .serviceName("alurafood-pedidos-" + config.env())
                .cluster(cluster)
                .cpu(config.fargateCpu())
                .memoryLimitMiB(config.fargateMemoryMiB())
                .desiredCount(config.desiredCount())
                .listenerPort(80)
                .publicLoadBalancer(true)
                .assignPublicIp(false)
                .taskSubnets(SubnetSelection.builder()
                        .subnetType(SubnetType.PRIVATE_WITH_EGRESS)
                        .build())
                .circuitBreaker(DeploymentCircuitBreaker.builder()
                        .rollback(true)
                        .build())
                .minHealthyPercent(100)
                .maxHealthyPercent(200)
                .healthCheckGracePeriod(Duration.seconds(60))
                .enableExecuteCommand(true)
                .taskImageOptions(ApplicationLoadBalancedTaskImageOptions.builder()
                        .image(ContainerImage.fromEcrRepository(repository, config.imageTag()))
                        .containerPort(8080)
                        .containerName("pedidos-ms")
                        .environment(environment)
                        .secrets(secrets)
                        .logDriver(LogDriver.awsLogs(AwsLogDriverProps.builder()
                                .logGroup(serviceLogGroup)
                                .streamPrefix("pedidos-ms")
                                .build()))
                        .build())
                .build();

        fargateService.getTargetGroup().configureHealthCheck(HealthCheck.builder()
                .path("/pedidos/porta")
                .healthyHttpCodes("200")
                .interval(Duration.seconds(30))
                .timeout(Duration.seconds(5))
                .healthyThresholdCount(2)
                .unhealthyThresholdCount(3)
                .build());
        fargateService.getTargetGroup().setAttribute("deregistration_delay.timeout_seconds", "30");

        String ecsServiceSecurityGroupId = fargateService.getService()
                .getConnections()
                .getSecurityGroups()
                .get(0)
                .getSecurityGroupId();

        CfnSecurityGroupIngress.Builder.create(this, "AllowEcsToPedidosDb")
                .groupId(dbSecurityGroup.getSecurityGroupId())
                .sourceSecurityGroupId(ecsServiceSecurityGroupId)
                .ipProtocol("tcp")
                .fromPort(3306)
                .toPort(3306)
                .description("Allow MySQL access exclusively from pedidos-ms Fargate tasks")
                .build();

        ScalableTaskCount scalableTarget = fargateService.getService().autoScaleTaskCount(EnableScalingProps.builder()
                .minCapacity(config.minCapacity())
                .maxCapacity(config.maxCapacity())
                .build());

        scalableTarget.scaleOnCpuUtilization("CpuScaling", CpuUtilizationScalingProps.builder()
                .targetUtilizationPercent(70)
                .scaleInCooldown(Duration.minutes(3))
                .scaleOutCooldown(Duration.minutes(2))
                .build());

        scalableTarget.scaleOnMemoryUtilization("MemoryScaling", MemoryUtilizationScalingProps.builder()
                .targetUtilizationPercent(65)
                .scaleInCooldown(Duration.minutes(3))
                .scaleOutCooldown(Duration.minutes(2))
                .build());

        scalableTarget.scaleOnRequestCount("RequestCountScaling", RequestCountScalingProps.builder()
                .requestsPerTarget(1000)
                .targetGroup(fargateService.getTargetGroup())
                .scaleInCooldown(Duration.minutes(3))
                .scaleOutCooldown(Duration.minutes(2))
                .build());

        Topic alertsTopic = Topic.Builder.create(this, "AluraFoodAlertsTopic")
                .displayName("AluraFood Pedidos Alerts (" + config.env() + ")")
                .build();

        if (config.alertEmail() != null) {
            alertsTopic.addSubscription(new EmailSubscription(config.alertEmail()));
        }

        SnsAction snsAction = new SnsAction(alertsTopic);

        Alarm cpuAlarm = Alarm.Builder.create(this, "PedidosCpuHighAlarm")
                .alarmDescription("ECS service CPU utilization above 85%")
                .metric(fargateService.getService().metricCpuUtilization(MetricOptions.builder()
                        .period(Duration.minutes(1))
                        .build()))
                .threshold(85)
                .evaluationPeriods(2)
                .comparisonOperator(ComparisonOperator.GREATER_THAN_OR_EQUAL_TO_THRESHOLD)
                .treatMissingData(TreatMissingData.NOT_BREACHING)
                .build();
        cpuAlarm.addAlarmAction(snsAction);

        Alarm memoryAlarm = Alarm.Builder.create(this, "PedidosMemoryHighAlarm")
                .alarmDescription("ECS service memory utilization above 85%")
                .metric(fargateService.getService().metricMemoryUtilization(MetricOptions.builder()
                        .period(Duration.minutes(1))
                        .build()))
                .threshold(85)
                .evaluationPeriods(2)
                .comparisonOperator(ComparisonOperator.GREATER_THAN_OR_EQUAL_TO_THRESHOLD)
                .treatMissingData(TreatMissingData.NOT_BREACHING)
                .build();
        memoryAlarm.addAlarmAction(snsAction);

        Alarm alb5xxAlarm = Alarm.Builder.create(this, "PedidosAlb5xxAlarm")
                .alarmDescription("ALB 5XX error count >= 5 in 1 minute")
                .metric(fargateService.getLoadBalancer().getMetrics().httpCodeElb(HttpCodeElb.ELB_5XX_COUNT, MetricOptions.builder()
                        .period(Duration.minutes(1))
                        .build()))
                .threshold(5)
                .evaluationPeriods(1)
                .comparisonOperator(ComparisonOperator.GREATER_THAN_OR_EQUAL_TO_THRESHOLD)
                .treatMissingData(TreatMissingData.NOT_BREACHING)
                .build();
        alb5xxAlarm.addAlarmAction(snsAction);

        Alarm unhealthyHostsAlarm = Alarm.Builder.create(this, "PedidosUnhealthyHostsAlarm")
                .alarmDescription("Target group has unhealthy Fargate tasks")
                .metric(fargateService.getTargetGroup().getMetrics().unhealthyHostCount(MetricOptions.builder()
                        .period(Duration.minutes(1))
                        .build()))
                .threshold(1)
                .evaluationPeriods(2)
                .comparisonOperator(ComparisonOperator.GREATER_THAN_OR_EQUAL_TO_THRESHOLD)
                .treatMissingData(TreatMissingData.NOT_BREACHING)
                .build();
        unhealthyHostsAlarm.addAlarmAction(snsAction);

        CfnOutput.Builder.create(this, "LoadBalancerDnsName")
                .value(fargateService.getLoadBalancer().getLoadBalancerDnsName())
                .description("Public ALB DNS name")
                .build();

        CfnOutput.Builder.create(this, "ServiceUrl")
                .value("http://" + fargateService.getLoadBalancer().getLoadBalancerDnsName())
                .description("Public URL for AluraFood pedidos-ms")
                .build();

        CfnOutput.Builder.create(this, "AlertsTopicArn")
                .value(alertsTopic.getTopicArn())
                .description("SNS Topic ARN for CloudWatch alarms")
                .build();
    }
}
