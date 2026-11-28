package com.myorg;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.assertions.Match;
import software.amazon.awscdk.assertions.Template;

import java.util.List;
import java.util.Map;

class AluraClusterStackTest {

    @Test
    void clusterShouldEnableContainerInsights() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("dev", "latest", null);
        AluraVpcStack vpcStack = new AluraVpcStack(app, "VpcClusterTest", config);
        AluraClusterStack clusterStack = new AluraClusterStack(app, "ClusterTest", vpcStack.getVpc(), config);
        Template template = Template.fromStack(clusterStack);

        template.hasResourceProperties("AWS::ECS::Cluster", Map.of(
                "ClusterName", "alurafood-cluster-dev",
                "ClusterSettings", Match.arrayWith(List.of(
                        Map.of("Name", "containerInsights", "Value", "enabled")
                ))
        ));
    }
}
