package com.myorg;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.Environment;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.assertions.Template;

import java.util.Map;

class AluraVpcStackTest {

    @Test
    void devVpcShouldHaveThreeTiersSingleNatS3EndpointAndFlowLogs() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("dev", "latest", null);
        AluraVpcStack stack = new AluraVpcStack(app, "VpcDevTest", config);
        Template template = Template.fromStack(stack);

        template.resourceCountIs("AWS::EC2::VPC", 1);
        template.resourceCountIs("AWS::EC2::Subnet", 6);
        template.resourceCountIs("AWS::EC2::NatGateway", 1);
        template.resourceCountIs("AWS::EC2::FlowLog", 1);
        template.hasResourceProperties("AWS::EC2::VPCEndpoint", Map.of(
                "VpcEndpointType", "Gateway"
        ));
        template.hasResourceProperties("AWS::Logs::LogGroup", Map.of(
                "LogGroupName", "/aws/vpc/alurafood-dev-flow-logs",
                "RetentionInDays", 7
        ));
    }

    @Test
    void prodVpcShouldProvisionThreeAzsAndThreeNatGateways() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("prod", "1.0.0", "ops@alurafood.com");
        StackProps prodProps = StackProps.builder()
                .env(Environment.builder()
                        .account("123456789012")
                        .region("us-east-1")
                        .build())
                .build();
        AluraVpcStack stack = new AluraVpcStack(app, "VpcProdTest", prodProps, config);
        Template template = Template.fromStack(stack);

        template.resourceCountIs("AWS::EC2::Subnet", 9);
        template.resourceCountIs("AWS::EC2::NatGateway", 3);
        template.hasResourceProperties("AWS::Logs::LogGroup", Map.of(
                "LogGroupName", "/aws/vpc/alurafood-prod-flow-logs",
                "RetentionInDays", 30
        ));
    }
}
