/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package io.spring.start.site.extension.dependency.springpulsar;

import io.spring.initializr.generator.spring.documentation.HelpDocument;
import io.spring.initializr.generator.spring.documentation.HelpDocumentCustomizer;

/**
 * {@link HelpDocumentCustomizer} that warns about the move of Spring for Apache Pulsar to
 * the Apache Pulsar project.
 *
 * @author Moritz Halbritter
 */
class SpringPulsarHelpDocumentCustomizer implements HelpDocumentCustomizer {

	private static final String MIGRATION_GUIDE_URL = "https://pulsar.apache.org/pulsar-spring/reference/migration.html";

	@Override
	public void customize(HelpDocument document) {
		document.getWarnings()
			.addItem("Spring for Apache Pulsar 2.0.8 is the final release from the Spring team. Development continues "
					+ "as Apache Pulsar support for Spring in the Apache Pulsar project. See the [migration guide]("
					+ MIGRATION_GUIDE_URL + ").");
	}

}
