package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Duration;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ec2.ISecurityGroup;
import software.amazon.awscdk.services.ec2.InstanceType;
import software.amazon.awscdk.services.ec2.SecurityGroup;
import software.amazon.awscdk.services.ec2.SubnetSelection;
import software.amazon.awscdk.services.ec2.SubnetType;
import software.amazon.awscdk.services.ec2.Vpc;
import software.amazon.awscdk.services.rds.Credentials;
import software.amazon.awscdk.services.rds.CredentialsBaseOptions;
import software.amazon.awscdk.services.rds.DatabaseInstance;
import software.amazon.awscdk.services.rds.DatabaseInstanceEngine;
import software.amazon.awscdk.services.rds.MySqlInstanceEngineProps;
import software.amazon.awscdk.services.rds.MysqlEngineVersion;
import software.amazon.awscdk.services.rds.StorageType;
import software.amazon.awscdk.services.secretsmanager.ISecret;
import software.constructs.Construct;

import java.util.Arrays;
import java.util.Collections;

/**
 * Encrypted, isolated Amazon RDS MySQL instance backed by AWS Secrets Manager credentials.
 */
public class AluraRdsStack extends Stack {
    private final DatabaseInstance database;
    private final SecurityGroup dbSecurityGroup;

    public AluraRdsStack(final Construct scope, final String id, final Vpc vpc, final EnvConfig config) {
        this(scope, id, null, vpc, config);
    }

    public AluraRdsStack(final Construct scope, final String id, final StackProps props, final Vpc vpc, final EnvConfig config) {
        super(scope, id, props);

        this.dbSecurityGroup = SecurityGroup.Builder.create(this, "PedidosDbSecurityGroup")
                .vpc(vpc)
                .description("Security group for AluraFood Pedidos RDS MySQL")
                .allowAllOutbound(false)
                .build();

        this.database = DatabaseInstance.Builder.create(this, "RdsPedidos")
                .instanceIdentifier("alurafood-pedidos-db-" + config.env())
                .databaseName("alurafoodpedidos")
                .engine(DatabaseInstanceEngine.mysql(MySqlInstanceEngineProps.builder()
                        .version(MysqlEngineVersion.VER_8_0)
                        .build()))
                .credentials(Credentials.fromGeneratedSecret("alurafood_admin", CredentialsBaseOptions.builder()
                        .secretName("alurafood/" + config.env() + "/pedidos-db-credentials")
                        .build()))
                .instanceType(InstanceType.of(config.rdsInstanceClass(), config.rdsInstanceSize()))
                .vpc(vpc)
                .vpcSubnets(SubnetSelection.builder()
                        .subnetType(SubnetType.PRIVATE_ISOLATED)
                        .build())
                .securityGroups(Collections.singletonList(this.dbSecurityGroup))
                .publiclyAccessible(false)
                .storageType(StorageType.GP3)
                .storageEncrypted(true)
                .allocatedStorage(config.rdsAllocatedStorage())
                .maxAllocatedStorage(config.rdsMaxAllocatedStorage())
                .multiAz(config.rdsMultiAz())
                .autoMinorVersionUpgrade(true)
                .backupRetention(Duration.days(config.rdsBackupRetentionDays()))
                .deletionProtection(config.rdsDeletionProtection())
                .removalPolicy(config.removalPolicy())
                .cloudwatchLogsExports(Arrays.asList("error", "slowquery"))
                .cloudwatchLogsRetention(config.logRetention())
                .build();

        CfnOutput.Builder.create(this, "PedidosDbEndpoint")
                .value(this.database.getDbInstanceEndpointAddress())
                .description("RDS MySQL endpoint hostname")
                .build();

        CfnOutput.Builder.create(this, "PedidosDbPort")
                .value(this.database.getDbInstanceEndpointPort())
                .description("RDS MySQL port")
                .build();

        CfnOutput.Builder.create(this, "PedidosDbSecretArn")
                .value(this.database.getSecret().getSecretArn())
                .description("Secrets Manager ARN storing RDS MySQL credentials")
                .build();
    }

    public DatabaseInstance getDatabase() {
        return database;
    }

    public ISecret getDatabaseSecret() {
        return database.getSecret();
    }

    public ISecurityGroup getDatabaseSecurityGroup() {
        return dbSecurityGroup;
    }
}
