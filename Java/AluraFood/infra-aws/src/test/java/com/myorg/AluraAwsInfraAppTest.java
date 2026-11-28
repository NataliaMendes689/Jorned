package com.myorg;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.assertions.Match;
import software.amazon.awscdk.assertions.Template;
import software.amazon.awscdk.cxapi.CloudAssembly;
import software.amazon.awscdk.cxapi.CloudFormationStackArtifact;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AluraAwsInfraAppTest {

    @Test
    void devAppShouldSynthesizeAllFiveStacksWithDependenciesAndGovernanceTags() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("dev", "latest", null);
        AluraAwsInfraApp.buildStacks(app, config);

        CloudAssembly assembly = app.synth();
        List<CloudFormationStackArtifact> stacks = assembly.getStacks();
        assertEquals(5, stacks.size());

        CloudFormationStackArtifact serviceArtifact = assembly.getStackByName("AluraServiceDev");
        assertNotNull(serviceArtifact);
        assertTrue(serviceArtifact.getDependencies().stream().anyMatch(s -> s.getId().equals("AluraClusterDev")));
        assertTrue(serviceArtifact.getDependencies().stream().anyMatch(s -> s.getId().equals("AluraEcrDev")));
        assertTrue(serviceArtifact.getDependencies().stream().anyMatch(s -> s.getId().equals("AluraRdsDev")));

        @SuppressWarnings("unchecked")
        Map<String, Object> rawTemplate = (Map<String, Object>) serviceArtifact.getTemplate();
        Template serviceTemplate = Template.fromJSON(rawTemplate);
        serviceTemplate.hasResourceProperties("AWS::SNS::Topic", Map.of(
                "Tags", Match.arrayWith(List.of(
                        Map.of("Key", "Environment", "Value", "dev"),
                        Map.of("Key", "ManagedBy", "Value", "AWS-CDK"),
                        Map.of("Key", "Project", "Value", "AluraFood")
                ))
        ));
    }

    @Test
    void prodAppShouldSynthesizeAllFiveStacks() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("prod", "1.0.0", null);
        AluraAwsInfraApp.buildStacks(app, config);

        CloudAssembly assembly = app.synth();
        assertEquals(5, assembly.getStacks().size());
        assertNotNull(assembly.getStackByName("AluraServiceProd"));
    }

    @Test
    void unsupportedEnvironmentShouldFailFast() {
        assertThrows(IllegalArgumentException.class,
                () -> EnvConfig.forEnvironment("staging", "latest", null));
    }
}
