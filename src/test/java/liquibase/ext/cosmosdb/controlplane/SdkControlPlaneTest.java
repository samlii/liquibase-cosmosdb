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

    @Test
    void replaceDatabaseThroughputExplainsThatTheDatabaseHasNoSharedThroughput() {
        when(client.getDatabase("db1")).thenReturn(database);
        final com.azure.cosmos.CosmosException notFound = org.mockito.Mockito.mock(com.azure.cosmos.CosmosException.class);
        when(notFound.getStatusCode()).thenReturn(404);
        org.mockito.Mockito.doThrow(notFound).when(database).replaceThroughput(any());

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        controlPlane.replaceDatabaseThroughput(ThroughputProperties.createManualThroughput(400)))
                .isInstanceOf(ControlPlaneException.class)
                .hasMessageContaining("Database 'db1' has no shared throughput");
    }

    @Test
    void replaceDatabaseThroughputPropagatesOtherErrors() {
        when(client.getDatabase("db1")).thenReturn(database);
        final com.azure.cosmos.CosmosException forbidden = org.mockito.Mockito.mock(com.azure.cosmos.CosmosException.class);
        when(forbidden.getStatusCode()).thenReturn(403);
        org.mockito.Mockito.doThrow(forbidden).when(database).replaceThroughput(any());

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        controlPlane.replaceDatabaseThroughput(ThroughputProperties.createManualThroughput(400)))
                .isSameAs(forbidden);
    }

    @Test
    void replaceDatabaseThroughputRecognisesTheEmulatorWordingForNoSharedThroughput() {
        when(client.getDatabase("db1")).thenReturn(database);
        final com.azure.cosmos.CosmosException badRequest = org.mockito.Mockito.mock(com.azure.cosmos.CosmosException.class);
        when(badRequest.getStatusCode()).thenReturn(400);
        when(badRequest.getMessage()).thenReturn("{\"innerErrorMessage\":\"No offers found for the resource db1\"}");
        org.mockito.Mockito.doThrow(badRequest).when(database).replaceThroughput(any());

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        controlPlane.replaceDatabaseThroughput(ThroughputProperties.createManualThroughput(400)))
                .isInstanceOf(ControlPlaneException.class)
                .hasMessageContaining("Database 'db1' has no shared throughput");
    }
}
