package com.myorg;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.assertions.Match;
import software.amazon.awscdk.assertions.Template;

import java.util.List;
import java.util.Map;

class AluraServiceStackTest {

    @Test
    void serviceShouldRunInPrivateSubnetsWithSecretsManagerHealthCheckAutoscalingAndAlarms() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("dev", "1.0.0", "alerts@alurafood.com");
        AluraVpcStack vpcStack = new AluraVpcStack(app, "VpcSvcTest", config);
        AluraEcrStack ecrStack = new AluraEcrStack(app, "EcrSvcTest", config);
        AluraClusterStack clusterStack = new AluraClusterStack(app, "ClusterSvcTest", vpcStack.getVpc(), config);
        AluraRdsStack rdsStack = new AluraRdsStack(app, "RdsSvcTest", vpcStack.getVpc(), config);
        AluraServiceStack serviceStack = new AluraServiceStack(
                app,
                "ServiceSvcTest",
                clusterStack.getCluster(),
                ecrStack.getRepository(),
                rdsStack.getDatabase(),
                rdsStack.getDatabaseSecret(),
                rdsStack.getDatabaseSecurityGroup(),
                config
        );

        Template template = Template.fromStack(serviceStack);

        template.hasResourceProperties("AWS::ECS::Service", Map.of(
                "ServiceName", "alurafood-pedidos-dev",
                "EnableExecuteCommand", true,
                "DeploymentConfiguration", Map.of(
                        "DeploymentCircuitBreaker", Map.of("Enable", true, "Rollback", true),
                        "MinimumHealthyPercent", 100,
                        "MaximumPercent", 200
                ),
                "NetworkConfiguration", Map.of(
                        "AwsvpcConfiguration", Map.of(
                                "AssignPublicIp", "DISABLED",
                                "SecurityGroups", Match.anyValue(),
                                "Subnets", Match.anyValue()
                        )
                )
        ));

        template.hasResourceProperties("AWS::ECS::TaskDefinition", Map.of(
                "ContainerDefinitions", Match.arrayWith(List.of(
                        Match.objectLike(Map.of(
                                "Name", "pedidos-ms",
                                "Secrets", Match.arrayWith(List.of(
                                        Match.objectLike(Map.of("Name", "SPRING_DATASOURCE_PASSWORD")),
                                        Match.objectLike(Map.of("Name", "SPRING_DATASOURCE_USERNAME"))
                                )),
                                "Environment", Match.arrayWith(List.of(
                                        Map.of("Name", "EUREKA_CLIENT_ENABLED", "Value", "false"),
                                        Map.of("Name", "SPRING_PROFILES_ACTIVE", "Value", "dev")
                                ))
                        ))
                ))
        ));

        template.hasResourceProperties("AWS::ElasticLoadBalancingV2::TargetGroup", Map.of(
                "HealthCheckPath", "/pedidos/porta",
                "Matcher", Map.of("HttpCode", "200")
        ));

        template.hasResourceProperties("AWS::EC2::SecurityGroupIngress", Map.of(
                "IpProtocol", "tcp",
                "FromPort", 3306,
                "ToPort", 3306
        ));

        template.hasResourceProperties("AWS::Logs::LogGroup", Map.of(
                "LogGroupName", "/ecs/alurafood-pedidos-dev",
                "RetentionInDays", 7
        ));

        template.resourceCountIs("AWS::ApplicationAutoScaling::ScalingPolicy", 3);
        template.resourceCountIs("AWS::CloudWatch::Alarm", 4);
        template.resourceCountIs("AWS::SNS::Topic", 1);
        template.resourceCountIs("AWS::SNS::Subscription", 1);
    }
}
