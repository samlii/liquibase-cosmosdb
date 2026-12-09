package liquibase.ext.cosmosdb.database;

import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.ThroughputProperties;
import liquibase.ext.cosmosdb.AbstractCosmosIntegrationTest;
import liquibase.ext.cosmosdb.controlplane.ControlPlaneException;
import lombok.SneakyThrows;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Shared database throughput through the SDK control plane. The ARM control plane is not covered by the emulator.
 * <p>
 * Switching between manual and autoscale is deliberately not tested: the emulator allows it, Azure rejects it.
 */
class DatabaseThroughputIT extends AbstractCosmosIntegrationTest {

    private static final String DATABASE = "throughput_it";

    private CosmosConnection connection;

    private String jsonConnectionString(final String extraProperties) {
        final CosmosConnectionString base = CosmosConnectionString.fromConnectionString(connectionString);
        final StringBuilder json = new StringBuilder("cosmosdb://{")
                .append("\"accountEndpoint\":\"").append(base.getAccountEndpoint().orElseThrow()).append("\",")
                .append("\"accountKey\":\"").append(base.getAccountKey().orElseThrow()).append("\",")
                .append("\"databaseName\":\"").append(DATABASE).append("\",");
        base.getConnectionMode().ifPresent(mode -> json.append("\"connectionMode\":\"").append(mode.name().toLowerCase()).append("\","));
        return json.append(extraProperties).append("\"skipControlPlane\":\"false\"}").toString();
    }

    @SneakyThrows
    private CosmosConnection open(final String extraProperties) {
        connection = new CosmosConnection();
        connection.open(jsonConnectionString(extraProperties), driver, driverProperties);
        return connection;
    }

    @SneakyThrows
    @AfterEach
    void deleteDatabase() {
        if (connection == null) {
            return;
        }
        connection.getControlPlane().deleteDatabase();
        connection.close();
        connection = null;
    }

    @Test
    void databaseIsCreatedWithManualSharedThroughputAndItCanBeReplaced() {
        open("\"databaseThroughput\":\"400\",");
        assertThat(connection.getCosmosDatabase().readThroughput().getProperties().getManualThroughput()).isEqualTo(400);

        connection.getControlPlane().replaceDatabaseThroughput(ThroughputProperties.createManualThroughput(500));

        assertThat(connection.getCosmosDatabase().readThroughput().getProperties().getManualThroughput()).isEqualTo(500);
    }

    @Test
    void databaseIsCreatedWithAutoscaleSharedThroughputAndItCanBeReplaced() {
        open("\"databaseMaxThroughput\":\"1000\",");
        assertThat(connection.getCosmosDatabase().readThroughput().getProperties().getAutoscaleMaxThroughput()).isEqualTo(1000);

        connection.getControlPlane().replaceDatabaseThroughput(ThroughputProperties.createAutoscaledThroughput(2000));

        assertThat(connection.getCosmosDatabase().readThroughput().getProperties().getAutoscaleMaxThroughput()).isEqualTo(2000);
    }

    @SneakyThrows
    @Test
    void throughputOfAnExistingDatabaseIsNotChangedByTheConnectionStringProperty() {
        open("\"databaseThroughput\":\"400\",");
        connection.close();

        open("\"databaseThroughput\":\"800\",");

        assertThat(connection.getCosmosDatabase().readThroughput().getProperties().getManualThroughput()).isEqualTo(400);
    }

    @Test
    void replacingThroughputOfADatabaseWithoutSharedThroughputExplainsWhy() {
        open("");
        connection.getControlPlane().createContainer(new CosmosContainerProperties("c1", "/null"), null, false);

        assertThatThrownBy(() -> connection.getControlPlane().replaceDatabaseThroughput(ThroughputProperties.createManualThroughput(400)))
                .isInstanceOf(ControlPlaneException.class)
                .hasMessageContaining("Database '" + DATABASE + "' has no shared throughput");
    }
}
