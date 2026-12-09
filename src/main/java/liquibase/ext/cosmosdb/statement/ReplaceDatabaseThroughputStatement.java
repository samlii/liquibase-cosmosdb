package liquibase.ext.cosmosdb.statement;

/*-
 * #%L
 * Liquibase CosmosDB Extension
 * %%
 * Copyright (C) 2020 Mastercard
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License").
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */

import com.azure.cosmos.models.ThroughputProperties;
import liquibase.ext.cosmosdb.database.CosmosLiquibaseDatabase;
import liquibase.nosql.statement.NoSqlExecuteStatement;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import static liquibase.ext.cosmosdb.statement.JsonUtils.toThroughputProperties;

@Getter
@EqualsAndHashCode(callSuper = true)
public class ReplaceDatabaseThroughputStatement extends AbstractCosmosStatement
        implements NoSqlExecuteStatement<CosmosLiquibaseDatabase> {

    public static final String COMMAND_NAME = "replaceThroughput";

    private final String throughputProperties;

    public ReplaceDatabaseThroughputStatement(final String throughputProperties) {
        this.throughputProperties = throughputProperties;
    }

    @Override
    public String getCommandName() {
        return COMMAND_NAME;
    }

    @Override
    public String toJs() {
        return "db." + getCommandName() + "(" + throughputProperties + ");";
    }

    @Override
    public void execute(final CosmosLiquibaseDatabase database) {
        final ThroughputProperties throughput = toThroughputProperties(throughputProperties);
        if (throughput == null) {
            throw new IllegalArgumentException(String.format(
                    "replaceDatabaseThroughput needs throughputProperties: a number (manual RU/s) or "
                            + "{\"maxThroughput\": <RU/s>} (autoscale), got '%s'", throughputProperties));
        }
        database.getControlPlane().replaceDatabaseThroughput(throughput);
    }
}
