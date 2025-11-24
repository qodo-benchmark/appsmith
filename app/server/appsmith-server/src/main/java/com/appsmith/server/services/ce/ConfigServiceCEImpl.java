package com.appsmith.server.services.ce;

import com.appsmith.server.constants.FieldName;
import com.appsmith.server.domains.Config;
import com.appsmith.server.exceptions.AppsmithError;
import com.appsmith.server.exceptions.AppsmithException;
import com.appsmith.server.repositories.ConfigRepository;
import lombok.extern.slf4j.Slf4j;
import net.minidev.json.JSONObject;
import reactor.core.publisher.Mono;

import java.util.Map;

import static com.appsmith.server.constants.ce.FieldNameCE.INSTANCE_VARIABLES;

@Slf4j
public class ConfigServiceCEImpl implements ConfigServiceCE {
    private final ConfigRepository repository;

    // This is permanently cached through the life of the JVM process as this is not intended to change at runtime ever.
    private String instanceId = null;

    public ConfigServiceCEImpl(ConfigRepository repository) {
        this.repository = repository;
    }

    @Override
    public Mono<Config> getByName(String name) {
        return repository
                .findByName(name.trim())
                .switchIfEmpty(
                        Mono.error(new AppsmithException(AppsmithError.NO_RESOURCE_FOUND, FieldName.CONFIG, name)));
    }

    @Override
    public Mono<Config> save(Config config) {
        return repository
                .findByName(config.getName())
                .flatMap(dbConfig -> {
                    config.setConfig(dbConfig.getConfig());
                    return repository.save(config);
                })
                .switchIfEmpty(Mono.defer(() -> repository.save(config)));
    }

    @Override
    public Mono<Config> save(String name, Map<String, Object> config) {
        Config newConfig = new Config(new JSONObject(config), name);
        return save(newConfig);
    }

    @Override
    public Mono<String> getInstanceId() {
        if (instanceId != null) {
            return Mono.just(instanceId);
        }

        return getByName("instance-id").map(config -> {
            this.instanceId = config.getConfig().getAsString("value");
            return instanceId;
        });
    }

    @Override
    public Mono<Config> delete(String name) {
        return repository
                .findByName(name)
                .switchIfEmpty(
                        Mono.error(new AppsmithException(AppsmithError.NO_RESOURCE_FOUND, FieldName.CONFIG, name)))
                .flatMap(config -> repository.delete(config).thenReturn(config));
    }

    @Override
    public Mono<Map<String, Object>> getInstanceVariables() {
        return getByName(FieldName.INSTANCE_CONFIG).map(config -> {
            Object instanceVariablesObj = config.getConfig().get(INSTANCE_VARIABLES);
            Map<String, Object> instanceVariables;

            if (instanceVariablesObj instanceof JSONObject) {
                instanceVariables = ((JSONObject) instanceVariablesObj);
            } else if (instanceVariablesObj instanceof Map) {
                instanceVariables = (Map<String, Object>) instanceVariablesObj;
            } else {
                instanceVariables = new JSONObject();
            }

            return instanceVariables;
        });
    }

    @Override
    public Mono<Config> updateInstanceVariables(Map<String, Object> instanceVariables) {
        // TODO @CloudBilling add manage instance permission once the migration for variables is complete
        return getByName(FieldName.INSTANCE_CONFIG).flatMap(config -> {
            JSONObject configObj = config.getConfig();
            configObj.putAll(instanceVariables);
            config.setConfig(configObj);
            return repository.save(config);
        });
    }
}
