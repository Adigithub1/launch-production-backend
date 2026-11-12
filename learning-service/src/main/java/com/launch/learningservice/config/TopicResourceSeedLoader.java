package com.launch.learningservice.config;

import java.io.InputStream;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.launch.learningservice.dto.LearningDtos.ImportResult;
import com.launch.learningservice.dto.LearningDtos.ResourceImportRequest;
import com.launch.learningservice.service.TopicResourceService;

/**
 * On startup, loads classpath:seed/topic-resources.json (if present) into
 * topic_resources. Safe to run on every start: items are upserted by roadmapKey
 * + nodeKey + type + title.
 */
@Component
public class TopicResourceSeedLoader implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(TopicResourceSeedLoader.class);

	private final TopicResourceService service;
	private final ResourceLoader loader;
	private final ObjectMapper mapper = new ObjectMapper();

	@Value("${launch.learning.seed-enabled:true}")
	private boolean enabled;

	@Value("${launch.learning.seed-file:classpath:seed/topic-resources.json}")
	private String seedFile;

	public TopicResourceSeedLoader(TopicResourceService service, ResourceLoader loader) {
		this.service = service;
		this.loader = loader;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (!enabled) {
			return;
		}
		try {
			Resource resource = loader.getResource(seedFile);
			if (!resource.exists()) {
				log.info("No topic resource seed file at {}", seedFile);
				return;
			}
			try (InputStream in = resource.getInputStream()) {
				List<ResourceImportRequest> items = mapper.readValue(in, new TypeReference<>() {
				});
				ImportResult result = service.importAll(items);
				log.info("Topic resources seeded: {} created, {} updated", result.created(), result.updated());
			}
		} catch (Exception e) {
			log.error("Topic resource seeding failed: {}", e.getMessage());
		}
	}
}
