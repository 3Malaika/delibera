package cm.sji.delibera.tools;

import jakarta.persistence.Entity;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.tool.schema.spi.SchemaManagementToolCoordinator;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Generates the PostgreSQL reference schema used by the Flyway baseline.
 * Run with: mvn -Dtest=SchemaDumpTest test
 */
class SchemaDumpTest {

    @Test
    void dumpPostgresSchema() throws Exception {
        List<Class<?>> entities = new ArrayList<>();
        Path root = Path.of("target/classes/cm/sji/delibera");
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(path -> path.toString().endsWith(".class"))
                    .filter(path -> !path.toString().contains("$"))
                    .forEach(path -> {
                        String name = root.relativize(path).toString()
                                .replace('\\', '.')
                                .replace('/', '.')
                                .replace(".class", "");
                        try {
                            Class<?> type = Class.forName("cm.sji.delibera." + name);
                            if (type.isAnnotationPresent(Entity.class)
                                    && !Modifier.isAbstract(type.getModifiers())) {
                                entities.add(type);
                            }
                        } catch (ClassNotFoundException ignored) {
                            // generated classes such as lambdas are not entities
                        }
                    });
        }
        entities.sort((a, b) -> a.getName().compareTo(b.getName()));
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
                .build();
        try {
            MetadataSources sources = new MetadataSources(registry);
            entities.forEach(sources::addAnnotatedClass);
            Metadata metadata = sources.buildMetadata();
            Files.createDirectories(Path.of("target/schema"));
            Map<String, Object> settings = new LinkedHashMap<>();
            settings.put("jakarta.persistence.schema-generation.scripts.action", "create");
            settings.put("jakarta.persistence.schema-generation.scripts.create-target",
                    "target/schema/schema-postgres.sql");
            settings.put("hibernate.hbm2ddl.delimiter", ";");
            settings.put("hibernate.format_sql", "true");
            SchemaManagementToolCoordinator.process(metadata, registry, settings, null);
            System.out.println("Entities: " + entities.size());
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
