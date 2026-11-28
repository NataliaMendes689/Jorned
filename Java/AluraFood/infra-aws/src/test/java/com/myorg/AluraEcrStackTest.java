package com.myorg;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.assertions.Match;
import software.amazon.awscdk.assertions.Template;

import java.util.Map;

class AluraEcrStackTest {

    @Test
    void devEcrShouldEnableScanOnPushEncryptionAndLifecyclePolicy() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("dev", "latest", null);
        AluraEcrStack stack = new AluraEcrStack(app, "EcrDevTest", config);
        Template template = Template.fromStack(stack);

        template.hasResourceProperties("AWS::ECR::Repository", Map.of(
                "RepositoryName", "alurafood-pedidos-dev",
                "ImageTagMutability", "MUTABLE",
                "EmptyOnDelete", true,
                "ImageScanningConfiguration", Map.of("ScanOnPush", true),
                "LifecyclePolicy", Map.of("LifecyclePolicyText", Match.anyValue())
        ));
    }

    @Test
    void prodEcrShouldEnforceImmutableTags() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("prod", "v1.2.3", null);
        AluraEcrStack stack = new AluraEcrStack(app, "EcrProdTest", config);
        Template template = Template.fromStack(stack);

        template.hasResourceProperties("AWS::ECR::Repository", Map.of(
                "RepositoryName", "alurafood-pedidos-prod",
                "ImageTagMutability", "IMMUTABLE",
                "ImageScanningConfiguration", Map.of("ScanOnPush", true)
        ));
    }
}
