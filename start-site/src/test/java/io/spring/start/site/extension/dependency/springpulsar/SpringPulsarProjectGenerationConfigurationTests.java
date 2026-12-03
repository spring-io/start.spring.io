/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package io.spring.start.site.extension.dependency.springpulsar;

import io.spring.initializr.generator.buildsystem.Build;
import io.spring.initializr.generator.buildsystem.Dependency;
import io.spring.initializr.generator.buildsystem.maven.MavenBuild;
import io.spring.initializr.generator.container.docker.compose.PortMapping;
import io.spring.initializr.generator.project.MutableProjectDescription;
import io.spring.initializr.generator.test.project.ProjectAssetTester;
import io.spring.initializr.generator.test.project.ProjectStructure;
import io.spring.initializr.generator.version.Version;
import io.spring.initializr.web.autoconfigure.InitializrAutoConfiguration;
import io.spring.initializr.web.project.ProjectRequest;
import io.spring.start.site.SupportedBootVersion;
import io.spring.start.site.container.DockerServiceResolver;
import io.spring.start.site.container.ServiceConnections;
import io.spring.start.site.container.ServiceConnectionsCustomizer;
import io.spring.start.site.container.SimpleDockerServiceResolver;
import io.spring.start.site.extension.AbstractExtensionTests;
import io.spring.start.site.extension.dependency.testcontainers.TestcontainersProjectGenerationConfiguration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Tests for {@link SpringPulsarProjectGenerationConfiguration}.
 *
 * @author Chris Bono
 */
class SpringPulsarProjectGenerationConfigurationTests extends AbstractExtensionTests {

	@Nested
	class PulsarDependencyConfigurationTests {

		@Test
		void pulsarBootStarterUsed() {
			ProjectRequest request = createProjectRequest("pulsar");
			ProjectStructure project = generateProject(request);
			assertThat(project).mavenBuild().hasDependency("org.springframework.boot", "spring-boot-starter-pulsar");
		}

	}

	@Nested
	class HelpDocumentTests {

		@Test
		void deprecationWarningAdded() {
			ProjectRequest request = createProjectRequest("pulsar");
			assertThat(helpDocument(request)).lines()
				.containsSubsequence("# Read Me First",
						"* Spring for Apache Pulsar 2.0.8 is the final release from the Spring team. "
								+ "Development continues as Apache Pulsar support for Spring in the Apache Pulsar project. "
								+ "See the [migration guide](https://pulsar.apache.org/pulsar-spring/reference/migration.html).");
		}

		@Test
		void deprecationWarningNotAddedWithoutPulsar() {
			ProjectRequest request = createProjectRequest("web");
			assertThat(helpDocument(request)).doesNotContain("Apache Pulsar");
		}

	}

	@Nested
	class DockerComposeConfigurationTests {

		@Test
		void serviceNotCreatedWhenDockerComposeNotSelected() {
			ProjectRequest request = createProjectRequest("pulsar");
			ProjectStructure structure = generateProject(request);
			assertThat(structure.getProjectDirectory().resolve("compose.yaml")).doesNotExist();
		}

		@Test
		void serviceCreatedWhenDockerComposeSelectedWithCompatibleBootVersion() {
			ProjectRequest request = createProjectRequest("docker-compose", "pulsar");
			assertThat(composeFile(request)).hasSameContentAs(new ClassPathResource("compose/pulsar.yaml"));
		}

	}

	@Nested
	class ServiceConnectionConfigurationTests {

		private final ProjectAssetTester projectTester = new ProjectAssetTester()
			.withConfiguration(SpringPulsarProjectGenerationConfiguration.class, InitializrAutoConfiguration.class,
					TestcontainersProjectGenerationConfiguration.class)
			.withBean(DockerServiceResolver.class, SimpleDockerServiceResolver::new)
			.withBean(Build.class, MavenBuild::new);

		@Test
		void connectionNotAddedWhenTestcontainersNotSelected() {
			MutableProjectDescription description = new MutableProjectDescription();
			description.setPlatformVersion(Version.parse(SupportedBootVersion.latest().getVersion()));
			description.addDependency("pulsar", mock(Dependency.class));
			this.projectTester.configure(description,
					(context) -> assertThat(context).doesNotHaveBean("pulsarServiceConnectionsCustomizer"));
		}

		@Test
		void connectionNotAddedWhenPulsarNotSelected() {
			MutableProjectDescription description = new MutableProjectDescription();
			description.setPlatformVersion(Version.parse(SupportedBootVersion.latest().getVersion()));
			description.addDependency("testcontainers", mock(Dependency.class));
			this.projectTester.configure(description,
					(context) -> assertThat(context).doesNotHaveBean("pulsarServiceConnectionsCustomizer"));
		}

		@Test
		void connectionAddedWhenTestcontainersAndPulsarSelectedWithCompatibleBootVersion() {
			MutableProjectDescription description = new MutableProjectDescription();
			description.setPlatformVersion(Version.parse(SupportedBootVersion.latest().getVersion()));
			description.addDependency("testcontainers", mock(Dependency.class));
			description.addDependency("pulsar", mock(Dependency.class));
			this.projectTester.configure(description,
					(context) -> assertThat(context)
						.getBean("pulsarServiceConnectionsCustomizer", ServiceConnectionsCustomizer.class)
						.satisfies((customizer) -> {
							ServiceConnections connections = new ServiceConnections();
							customizer.customize(connections);
							assertPulsarServiceConnectionAdded(connections);
						}));
		}

		private void assertPulsarServiceConnectionAdded(ServiceConnections connections) {
			assertThat(connections.values()).first().satisfies((connection) -> {
				assertThat(connection.id()).isEqualTo("pulsar");
				assertThat(connection.containerClassName()).isEqualTo("org.testcontainers.pulsar.PulsarContainer");
				assertThat(connection.isGenericContainer()).isFalse();
				assertThat(connection.containerClassNameGeneric()).isFalse();
				assertThat(connection.dockerService()).satisfies((dockerService) -> {
					assertThat(dockerService.getImage()).isEqualTo("apachepulsar/pulsar");
					assertThat(dockerService.getImageTag()).isEqualTo("latest");
					assertThat(dockerService.getWebsite()).isEqualTo("https://hub.docker.com/r/apachepulsar/pulsar");
					assertThat(dockerService.getCommand()).isEqualTo("bin/pulsar standalone");
					assertThat(dockerService.getPorts()).extracting(PortMapping::getContainerPort)
						.containsExactlyInAnyOrder(8080, 6650);
				});
			});
		}

	}

}
