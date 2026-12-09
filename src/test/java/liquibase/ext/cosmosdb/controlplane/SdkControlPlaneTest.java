package liquibase.ext.cosmosdb.controlplane;

import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.models.ThroughputProperties;
import liquibase.ext.cosmosdb.database.CosmosClientProxy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SdkControlPlaneTest {

    @Mock
    private CosmosClientProxy client;
    @Mock
    private CosmosDatabase database;

    private SdkControlPlane controlPlane;

    @BeforeEach
    void setUp() {
        controlPlane = new SdkControlPlane(client, "db1");
    }

    @Test
    void createDatabaseWithoutThroughputUsesTheSimpleOverload() {
        controlPlane.createDatabaseIfNotExists(null);

        verify(client).createDatabaseIfNotExists("db1");
        verify(client, never()).createDatabaseIfNotExists(any(String.class), any(ThroughputProperties.class));
    }

    @Test
    void createDatabaseWithThroughputPassesItOn() {
        final ThroughputProperties throughput = ThroughputProperties.createManualThroughput(400);

        controlPlane.createDatabaseIfNotExists(throughput);

        verify(client).createDatabaseIfNotExists("db1", throughput);
    }

    @Test
    void replaceDatabaseThroughputReplacesTheThroughputOfTheDatabase() {
        when(client.getDatabase("db1")).thenReturn(database);
        final ThroughputProperties throughput = ThroughputProperties.createAutoscaledThroughput(4000);

        controlPlane.replaceDatabaseThroughput(throughput);

        verify(database).replaceThroughput(throughput);
    }
}
