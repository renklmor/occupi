package ch.zhaw.it.pm3.occupi.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SystemStatusResponseTest {

    @Test
    void defaultConstructor_setsMaintenanceFalseAndInfoSeverity() {
        SystemStatusResponse response = new SystemStatusResponse();

        assertThat(response.isMaintenanceEnabled()).isFalse();
        assertThat(response.getMessage()).isEmpty();
        assertThat(response.getSeverity()).isEqualTo("INFO");
        assertThat(response.getEventVisibleMonths()).isEqualTo(3);
    }

    @Test
    void allArgsConstructor_setsAllFields() {
        SystemStatusResponse response = new SystemStatusResponse(true, "Down for repairs", "WARNING");

        assertThat(response.isMaintenanceEnabled()).isTrue();
        assertThat(response.getMessage()).isEqualTo("Down for repairs");
        assertThat(response.getSeverity()).isEqualTo("WARNING");
        assertThat(response.getEventVisibleMonths()).isEqualTo(3);
    }

    @Test
    void allArgsConstructorWithVisibleMonths_setsAllFields() {
        SystemStatusResponse response = new SystemStatusResponse(true, "Down for repairs", "WARNING", 6);

        assertThat(response.isMaintenanceEnabled()).isTrue();
        assertThat(response.getMessage()).isEqualTo("Down for repairs");
        assertThat(response.getSeverity()).isEqualTo("WARNING");
        assertThat(response.getEventVisibleMonths()).isEqualTo(6);
    }

    @Test
    void settersUpdateAllFields() {
        SystemStatusResponse response = new SystemStatusResponse();

        response.setMaintenanceEnabled(true);
        response.setMessage("Scheduled outage");
        response.setSeverity("ERROR");
        response.setEventVisibleMonths(8);

        assertThat(response.isMaintenanceEnabled()).isTrue();
        assertThat(response.getMessage()).isEqualTo("Scheduled outage");
        assertThat(response.getSeverity()).isEqualTo("ERROR");
        assertThat(response.getEventVisibleMonths()).isEqualTo(8);
    }

    @Test
    void toString_includesAllFields() {
        SystemStatusResponse response = new SystemStatusResponse(true, "msg", "INFO");

        String text = response.toString();

        assertThat(text)
                .contains("maintenanceEnabled=true")
                .contains("message='msg'")
                .contains("severity='INFO'")
                .contains("eventVisibleMonths=3");
    }
}
