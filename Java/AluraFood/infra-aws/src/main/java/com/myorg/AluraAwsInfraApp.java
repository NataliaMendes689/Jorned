package com.myorg;

import software.amazon.awscdk.App;
import software.amazon.awscdk.Tags;

/**
 * Entry point for synthesizing AluraFood AWS CDK infrastructure stacks.
 */
public class AluraAwsInfraApp {

    public static void main(final String[] args) {
        App app = new App();
        EnvConfig config = EnvConfig.fromContext(app);

        buildStacks(app, config);

        app.synth();
    }

    static void buildStacks(final App app, final EnvConfig config) {
        String envSuffix = capitalize(config.env());

        AluraVpcStack vpcStack = new AluraVpcStack(app, "AluraVpc" + envSuffix, config);

        AluraEcrStack ecrStack = new AluraEcrStack(app, "AluraEcr" + envSuffix, config);

        AluraClusterStack clusterStack = new AluraClusterStack(app, "AluraCluster" + envSuffix, vpcStack.getVpc(), config);
        clusterStack.addStackDependency(vpcStack);

        AluraRdsStack rdsStack = new AluraRdsStack(app, "AluraRds" + envSuffix, vpcStack.getVpc(), config);
        rdsStack.addStackDependency(vpcStack);

        AluraServiceStack serviceStack = new AluraServiceStack(
                app,
                "AluraService" + envSuffix,
                clusterStack.getCluster(),
                ecrStack.getRepository(),
                rdsStack.getDatabase(),
                rdsStack.getDatabaseSecret(),
                rdsStack.getDatabaseSecurityGroup(),
                config
        );
        serviceStack.addStackDependency(clusterStack);
        serviceStack.addStackDependency(ecrStack);
        serviceStack.addStackDependency(rdsStack);

        Tags.of(app).add("Project", "AluraFood");
        Tags.of(app).add("Environment", config.env());
        Tags.of(app).add("ManagedBy", "AWS-CDK");
        Tags.of(app).add("Component", "Infra-AWS");
    }

    private static String capitalize(final String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
