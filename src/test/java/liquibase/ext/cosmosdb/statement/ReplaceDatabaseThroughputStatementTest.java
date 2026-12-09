package liquibase.ext.cosmosdb.statement;

import com.azure.cosmos.models.ThroughputProperties;
import liquibase.ext.cosmosdb.controlplane.CosmosControlPlane;
import liquibase.ext.cosmosdb.database.CosmosLiquibaseDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReplaceDatabaseThroughputStatementTest {

    @Mock
    private CosmosLiquibaseDatabase database;
    @Mock
    private CosmosControlPlane controlPlane;

    @Test
    void manualThroughputIsPassedToTheControlPlane() {
        when(database.getControlPlane()).thenReturn(controlPlane);

        new ReplaceDatabaseThroughputStatement("800").execute(database);

        final ArgumentCaptor<ThroughputProperties> captor = ArgumentCaptor.forClass(ThroughputProperties.class);
        verify(controlPlane).replaceDatabaseThroughput(captor.capture());
        assertThat(captor.getValue().getManualThroughput()).isEqualTo(800);
    }

    @Test
    void autoscaleThroughputIsPassedToTheControlPlane() {
        when(database.getControlPlane()).thenReturn(controlPlane);

        new ReplaceDatabaseThroughputStatement("{\"maxThroughput\": 4000}").execute(database);

        final ArgumentCaptor<ThroughputProperties> captor = ArgumentCaptor.forClass(ThroughputProperties.class);
        verify(controlPlane).replaceDatabaseThroughput(captor.capture());
        assertThat(captor.getValue().getAutoscaleMaxThroughput()).isEqualTo(4000);
    }

    @Test
    void missingOrUnrecognisedThroughputFailsInsteadOfDoingNothing() {
        for (final String value : new String[]{null, "", "  ", "{\"maxThroughtput\": 4000}"}) {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> new ReplaceDatabaseThroughputStatement(value).execute(database))
                    .withMessageContaining("throughputProperties");
        }
        verifyNoInteractions(controlPlane);
    }
}
