package team.syndicate.terraform.engine.management.credentials;

@FunctionalInterface
public interface ITerraformCredentialsProvider<C> {

    C provide(final String parentId);
}
