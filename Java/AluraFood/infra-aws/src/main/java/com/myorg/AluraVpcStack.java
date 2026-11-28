package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ec2.FlowLogDestination;
import software.amazon.awscdk.services.ec2.FlowLogOptions;
import software.amazon.awscdk.services.ec2.GatewayVpcEndpointAwsService;
import software.amazon.awscdk.services.ec2.GatewayVpcEndpointOptions;
import software.amazon.awscdk.services.ec2.SubnetConfiguration;
import software.amazon.awscdk.services.ec2.SubnetType;
import software.amazon.awscdk.services.ec2.Vpc;
import software.amazon.awscdk.services.logs.LogGroup;
import software.constructs.Construct;

import java.util.Arrays;

/**
 * 3-tier VPC (Public, Private with Egress, Private Isolated) with S3 Gateway Endpoint and VPC Flow Logs.
 */
public class AluraVpcStack extends Stack {
    private final Vpc vpc;

    public AluraVpcStack(final Construct scope, final String id, final EnvConfig config) {
        this(scope, id, null, config);
    }

    public AluraVpcStack(final Construct scope, final String id, final StackProps props, final EnvConfig config) {
        super(scope, id, props);

        this.vpc = Vpc.Builder.create(this, "AluraVpc")
                .vpcName("alurafood-vpc-" + config.env())
                .maxAzs(config.maxAzs())
                .natGateways(config.natGateways())
                .subnetConfiguration(Arrays.asList(
                        SubnetConfiguration.builder()
                                .name("Public")
                                .subnetType(SubnetType.PUBLIC)
                                .cidrMask(24)
                                .build(),
                        SubnetConfiguration.builder()
                                .name("Application")
                                .subnetType(SubnetType.PRIVATE_WITH_EGRESS)
                                .cidrMask(24)
                                .build(),
                        SubnetConfiguration.builder()
                                .name("Database")
                                .subnetType(SubnetType.PRIVATE_ISOLATED)
                                .cidrMask(24)
                                .build()
                ))
                .build();

        this.vpc.addGatewayEndpoint("S3GatewayEndpoint", GatewayVpcEndpointOptions.builder()
                .service(GatewayVpcEndpointAwsService.S3)
                .build());

        RemovalPolicy logRemovalPolicy = config.removalPolicy() == RemovalPolicy.DESTROY
                ? RemovalPolicy.DESTROY
                : RemovalPolicy.RETAIN;

        LogGroup flowLogsGroup = LogGroup.Builder.create(this, "VpcFlowLogsGroup")
                .logGroupName("/aws/vpc/alurafood-" + config.env() + "-flow-logs")
                .retention(config.logRetention())
                .removalPolicy(logRemovalPolicy)
                .build();

        this.vpc.addFlowLog("VpcFlowLog", FlowLogOptions.builder()
                .destination(FlowLogDestination.toCloudWatchLogs(flowLogsGroup))
                .build());

        CfnOutput.Builder.create(this, "VpcId")
                .value(this.vpc.getVpcId())
                .description("ID of the AluraFood 3-tier VPC")
                .build();
    }

    public Vpc getVpc() {
        return vpc;
    }
}
