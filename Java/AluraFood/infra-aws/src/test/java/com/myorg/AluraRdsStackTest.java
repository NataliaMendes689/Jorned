package com.myorg;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.assertions.Template;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AluraRdsStackTest {

    @Test
    void devRdsShouldUseSecretsManagerEncryptionAndNoOpenIngressOrPasswordOutput() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("dev", "latest", null);
        AluraVpcStack vpcStack = new AluraVpcStack(app, "VpcRdsDevTest", config);
        AluraRdsStack rdsStack = new AluraRdsStack(app, "RdsDevTest", vpcStack.getVpc(), config);
        Template template = Template.fromStack(rdsStack);

        template.hasResourceProperties("AWS::RDS::DBInstance", Map.of(
                "DBInstanceIdentifier", "alurafood-pedidos-db-dev",
                "DBInstanceClass", "db.t3.micro",
                "StorageType", "gp3",
                "StorageEncrypted", true,
                "PubliclyAccessible", false,
                "MultiAZ", false,
                "DeletionProtection", false,
                "EnableCloudwatchLogsExports", List.of("error", "slowquery")
        ));

        template.resourceCountIs("AWS::SecretsManager::Secret", 1);

        Map<String, Object> rawTemplate = template.toJSON();
        String serialized = rawTemplate.toString();
        assertFalse(serialized.contains("0.0.0.0/0"), "RDS security group must never allow 0.0.0.0/0");
        assertFalse(serialized.contains("pedidos-db-senha"), "RDS outputs must never expose plaintext password");

        @SuppressWarnings("unchecked")
        Map<String, Object> outputs = (Map<String, Object>) rawTemplate.get("Outputs");
        assertTrue(outputs.containsKey("PedidosDbEndpoint"));
        assertTrue(outputs.containsKey("PedidosDbPort"));
        assertTrue(outputs.containsKey("PedidosDbSecretArn"));
    }

    @Test
    void prodRdsShouldEnableMultiAzAndDeletionProtection() {
        App app = new App();
        EnvConfig config = EnvConfig.forEnvironment("prod", "1.0.0", null);
        AluraVpcStack vpcStack = new AluraVpcStack(app, "VpcRdsProdTest", config);
        AluraRdsStack rdsStack = new AluraRdsStack(app, "RdsProdTest", vpcStack.getVpc(), config);
        Template template = Template.fromStack(rdsStack);

        template.hasResourceProperties("AWS::RDS::DBInstance", Map.of(
                "DBInstanceIdentifier", "alurafood-pedidos-db-prod",
                "DBInstanceClass", "db.t3.small",
                "MultiAZ", true,
                "DeletionProtection", true,
                "BackupRetentionPeriod", 7
        ));
    }
}
