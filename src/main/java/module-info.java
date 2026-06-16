module team.syndicate.terraform.engine {
    // Spring
    requires spring.context;
    requires spring.beans;
    requires spring.vault.core;
    requires spring.web;
    requires spring.amqp;
    // Rabbit
    requires spring.rabbit;
    requires com.rabbitmq.client;
    // JSON
    requires transitive com.fasterxml.jackson.core;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.joda;
    // Logs
    requires org.slf4j;
    // AWS
    requires software.amazon.awssdk.auth;
    requires software.amazon.awssdk.core;
    requires software.amazon.awssdk.regions;
    // S3
    requires software.amazon.awssdk.services.s3;
    requires software.amazon.awssdk.transfer.s3;
    // GIT checkout
    requires org.eclipse.jgit;
    // GitHub API
    requires org.kohsuke.github.api;
    // GitLab API
    requires gitlab4j.api;

    exports team.syndicate.terraform.engine.config;
    exports team.syndicate.terraform.engine.management.credentials;
    exports team.syndicate.terraform.engine.management.interfaces.model;
    exports team.syndicate.terraform.engine.management.interfaces.service;
    exports team.syndicate.terraform.engine.management.interfaces.webhook;
    exports team.syndicate.terraform.engine.management.model;
    exports team.syndicate.terraform.engine.management.paas;
    exports team.syndicate.terraform.engine.management.rabbit;
    exports team.syndicate.terraform.engine.management.resource;
    exports team.syndicate.terraform.engine.management.template;
    exports team.syndicate.terraform.engine.management.git;
    exports team.syndicate.terraform.engine.git.manager;
    exports team.syndicate.terraform.engine.utils;
    exports team.syndicate.terraform.engine.terraform.executor.task;
    exports team.syndicate.terraform.engine.terraform.integration;
    exports team.syndicate.terraform.engine.terraform.integration.model;
    exports team.syndicate.terraform.engine.terraform.integration.manager;
    exports team.syndicate.terraform.engine.terraform.integration.task;
    exports team.syndicate.terraform.engine.terraform.variable.context;
    exports team.syndicate.terraform.engine.terraform.variable.prefix;
}