package com.myorg;

import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.services.ec2.InstanceClass;
import software.amazon.awscdk.services.ec2.InstanceSize;
import software.amazon.awscdk.services.ecr.TagMutability;
import software.amazon.awscdk.services.logs.RetentionDays;
import software.constructs.Construct;

import java.util.Locale;

/**
 * Environment-specific configuration resolved from CDK context ({@code -c env=dev|prod}).
 */
public record EnvConfig(
        String env,
        String imageTag,
        String alertEmail,
        int maxAzs,
        int natGateways,
        InstanceClass rdsInstanceClass,
        InstanceSize rdsInstanceSize,
        boolean rdsMultiAz,
        int rdsAllocatedStorage,
        int rdsMaxAllocatedStorage,
        int rdsBackupRetentionDays,
        boolean rdsDeletionProtection,
        RemovalPolicy removalPolicy,
        int fargateCpu,
        int fargateMemoryMiB,
        int desiredCount,
        int minCapacity,
        int maxCapacity,
        RetentionDays logRetention,
        int ecrMaxImageCount,
        TagMutability ecrTagMutability
) {
    public static EnvConfig fromContext(final Construct scope) {
        String rawEnv = stringContext(scope, "env");
        String rawTag = stringContext(scope, "imageTag");
        String rawEmail = stringContext(scope, "alertEmail");
        return forEnvironment(rawEnv, rawTag, rawEmail);
    }

    public static EnvConfig forEnvironment(final String rawEnv, final String rawImageTag, final String rawAlertEmail) {
        String normalizedEnv = (rawEnv == null || rawEnv.isBlank())
                ? "dev"
                : rawEnv.trim().toLowerCase(Locale.ROOT);
        String imageTag = (rawImageTag == null || rawImageTag.isBlank())
                ? "latest"
                : rawImageTag.trim();
        String alertEmail = (rawAlertEmail == null || rawAlertEmail.isBlank())
                ? null
                : rawAlertEmail.trim();

        return switch (normalizedEnv) {
            case "dev" -> new EnvConfig(
                    "dev",
                    imageTag,
                    alertEmail,
                    2,
                    1,
                    InstanceClass.BURSTABLE3,
                    InstanceSize.MICRO,
                    false,
                    20,
                    50,
                    1,
                    false,
                    RemovalPolicy.DESTROY,
                    512,
                    1024,
                    1,
                    1,
                    3,
                    RetentionDays.ONE_WEEK,
                    10,
                    TagMutability.MUTABLE
            );
            case "prod" -> new EnvConfig(
                    "prod",
                    imageTag,
                    alertEmail,
                    3,
                    3,
                    InstanceClass.BURSTABLE3,
                    InstanceSize.SMALL,
                    true,
                    50,
                    200,
                    7,
                    true,
                    RemovalPolicy.SNAPSHOT,
                    1024,
                    2048,
                    2,
                    2,
                    6,
                    RetentionDays.ONE_MONTH,
                    25,
                    TagMutability.IMMUTABLE
            );
            default -> throw new IllegalArgumentException(
                    "Unsupported environment '" + normalizedEnv + "'. Expected 'dev' or 'prod'."
            );
        };
    }

    private static String stringContext(final Construct scope, final String key) {
        Object value = scope.getNode().tryGetContext(key);
        return value == null ? null : value.toString();
    }
}
