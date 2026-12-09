package liquibase.ext.cosmosdb.change;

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

import liquibase.change.ChangeMetaData;
import liquibase.change.DatabaseChange;
import liquibase.database.Database;
import liquibase.ext.cosmosdb.statement.ReplaceDatabaseThroughputStatement;
import liquibase.statement.SqlStatement;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@DatabaseChange(name = "replaceDatabaseThroughput",
        description = "Replace the shared throughput of the database " +
                "https://learn.microsoft.com/en-us/java/api/com.azure.cosmos.cosmosdatabase.replacethroughput",
        priority = ChangeMetaData.PRIORITY_DEFAULT, appliesTo = "database")
@NoArgsConstructor
@Getter
@Setter
public class ReplaceDatabaseThroughputChange extends AbstractCosmosChange {

    private String throughputProperties;

    @Override
    public String getConfirmationMessage() {
        return "Database throughput replaced: " + throughputProperties;
    }

    @Override
    public SqlStatement[] generateStatements(final Database database) {
        return new SqlStatement[]{
                new ReplaceDatabaseThroughputStatement(throughputProperties)
        };
    }
}
