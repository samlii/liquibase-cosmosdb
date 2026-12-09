package liquibase.ext.cosmosdb.controlplane;

import java.util.Locale;

/**
 * Cosmos answers a failed database throughput change with a bare 404 or 400 and a service message that does not
 * say what to do. These turn the two cases that users hit into messages that do.
 */
final class DatabaseThroughputErrors {

    private static final int MAX_SERVICE_MESSAGE = 300;

    private DatabaseThroughputErrors() {
    }

    /**
     * @return the exception to throw for a failed throughput replace, or {@code null} to rethrow the original error
     */
    static ControlPlaneException translate(final String databaseName, final int statusCode, final String serviceMessage) {
        final String message = serviceMessage == null ? "" : serviceMessage.toLowerCase(Locale.ROOT);
        // 404 from ARM; the emulator answers a 400 "No offers found for the resource"
        if (statusCode == 404 || message.contains("no offers found")) {
            return noSharedThroughput(databaseName);
        }
        if (statusCode == 400 && (message.contains("autoscale") || message.contains("manual"))) {
            return modeMismatch(databaseName, serviceMessage);
        }
        return null;
    }

    static ControlPlaneException noSharedThroughput(final String databaseName) {
        return new ControlPlaneException(String.format(
                "Database '%s' has no shared throughput to replace. Shared throughput can only be set when the database "
                        + "is created (databaseThroughput or databaseMaxThroughput in the connection string, or in your "
                        + "Terraform or az cli definition when the control plane is skipped). Throughput set on a "
                        + "container is changed with replaceContainer.", databaseName));
    }

    static ControlPlaneException modeMismatch(final String databaseName, final String serviceMessage) {
        return new ControlPlaneException(String.format(
                "Cannot replace the throughput of database '%s': replaceDatabaseThroughput cannot switch between manual "
                        + "and autoscale. Use the same mode the database has now, or migrate it first (az cosmosdb sql "
                        + "database throughput migrate). Cosmos said: %s", databaseName, shorten(serviceMessage)));
    }

    /**
     * The service message ends in an activity id and request details that only add noise.
     */
    static String shorten(final String serviceMessage) {
        if (serviceMessage == null) {
            return "(no message)";
        }
        String text = serviceMessage;
        final int activity = text.indexOf("ActivityId");
        if (activity > 0) {
            text = text.substring(0, activity);
        }
        text = text.replaceAll("\\s+", " ").trim();
        return text.length() > MAX_SERVICE_MESSAGE ? text.substring(0, MAX_SERVICE_MESSAGE) + "..." : text;
    }
}
