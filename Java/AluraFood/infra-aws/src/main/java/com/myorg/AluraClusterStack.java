package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ec2.Vpc;
import software.amazon.awscdk.services.ecs.Cluster;
import software.amazon.awscdk.services.ecs.ContainerInsights;
import software.constructs.Construct;

/**
 * ECS Cluster stack with Container Insights enabled.
 */
public class AluraClusterStack extends Stack {
    private final Cluster cluster;

    public AluraClusterStack(final Construct scope, final String id, final Vpc vpc, final EnvConfig config) {
        this(scope, id, null, vpc, config);
    }

    public AluraClusterStack(final Construct scope, final String id, final StackProps props, final Vpc vpc, final EnvConfig config) {
        super(scope, id, props);

        this.cluster = Cluster.Builder.create(this, "AluraCluster")
                .clusterName("alurafood-cluster-" + config.env())
                .vpc(vpc)
                .containerInsightsV2(ContainerInsights.ENABLED)
                .build();

        CfnOutput.Builder.create(this, "ClusterName")
                .value(this.cluster.getClusterName())
                .description("ECS cluster name")
                .build();

        CfnOutput.Builder.create(this, "ClusterArn")
                .value(this.cluster.getClusterArn())
                .description("ECS cluster ARN")
                .build();
    }

    public Cluster getCluster() {
        return cluster;
    }
}
