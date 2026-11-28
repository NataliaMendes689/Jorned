package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Duration;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ecr.IRepository;
import software.amazon.awscdk.services.ecr.LifecycleRule;
import software.amazon.awscdk.services.ecr.Repository;
import software.amazon.awscdk.services.ecr.RepositoryEncryption;
import software.amazon.awscdk.services.ecr.TagStatus;
import software.constructs.Construct;

import java.util.Arrays;

/**
 * Managed Amazon ECR repository for pedidos-ms with vulnerability scanning and lifecycle retention rules.
 */
public class AluraEcrStack extends Stack {
    private final Repository repository;

    public AluraEcrStack(final Construct scope, final String id, final EnvConfig config) {
        this(scope, id, null, config);
    }

    public AluraEcrStack(final Construct scope, final String id, final StackProps props, final EnvConfig config) {
        super(scope, id, props);

        boolean destroyOnDelete = config.removalPolicy() == RemovalPolicy.DESTROY;
        RemovalPolicy repoRemovalPolicy = destroyOnDelete ? RemovalPolicy.DESTROY : RemovalPolicy.RETAIN;

        this.repository = Repository.Builder.create(this, "PedidosRepository")
                .repositoryName("alurafood-pedidos-" + config.env())
                .imageScanOnPush(true)
                .imageTagMutability(config.ecrTagMutability())
                .encryption(RepositoryEncryption.AES_256)
                .removalPolicy(repoRemovalPolicy)
                .emptyOnDelete(destroyOnDelete)
                .lifecycleRules(Arrays.asList(
                        LifecycleRule.builder()
                                .description("Expire untagged images after 7 days")
                                .rulePriority(1)
                                .tagStatus(TagStatus.UNTAGGED)
                                .maxImageAge(Duration.days(7))
                                .build(),
                        LifecycleRule.builder()
                                .description("Retain most recent tagged images")
                                .rulePriority(2)
                                .tagStatus(TagStatus.ANY)
                                .maxImageCount(config.ecrMaxImageCount())
                                .build()
                ))
                .build();

        CfnOutput.Builder.create(this, "PedidosEcrRepositoryUri")
                .value(this.repository.getRepositoryUri())
                .description("ECR URI for pedidos-ms container images")
                .build();

        CfnOutput.Builder.create(this, "PedidosEcrRepositoryArn")
                .value(this.repository.getRepositoryArn())
                .description("ECR ARN for pedidos-ms container images")
                .build();
    }

    public IRepository getRepository() {
        return repository;
    }
}
