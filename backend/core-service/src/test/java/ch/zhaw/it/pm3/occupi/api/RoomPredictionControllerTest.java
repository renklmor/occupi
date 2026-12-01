package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.prediction.PredictionRange;
import ch.zhaw.it.pm3.occupi.prediction.PredictionSlot;
import ch.zhaw.it.pm3.occupi.prediction.RoomPredictionResponse;
import ch.zhaw.it.pm3.occupi.prediction.RoomPredictionService;
import ch.zhaw.it.pm3.occupi.prediction.UtilizationLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomPredictionControllerTest {

    @Mock private RoomPredictionService predictionService;

    private RoomPredictionController controller;

    @BeforeEach
    void setUp() {
        controller = new RoomPredictionController(predictionService);
    }

    @Test
    void getRoomPrediction_delegatesToService() {
        RoomPredictionResponse expected = new RoomPredictionResponse(
                "Gebäude O", "O6.16", 30, "weighted-average",
                LocalDateTime.now(), true, List.of()
        );
        when(predictionService.getRoomPrediction(eq("Gebäude O"), eq("O6.16"), any(PredictionRange.class)))
                .thenReturn(expected);

        RoomPredictionResponse result = controller.getRoomPrediction("Gebäude O", "O6.16", null);

        assertThat(result).isSameAs(expected);
        verify(predictionService).getRoomPrediction("Gebäude O", "O6.16", PredictionRange.LEGACY);
    }

    @Test
    void getRoomPrediction_missingRangeDefaultsToLegacy() {
        when(predictionService.getRoomPrediction(any(), any(), any())).thenReturn(stubResponse());

        controller.getRoomPrediction("BuildingX", "RoomY", null);

        verify(predictionService).getRoomPrediction("BuildingX", "RoomY", PredictionRange.LEGACY);
    }

    @Test
    void getRoomPrediction_hourlyRange_isParsed() {
        when(predictionService.getRoomPrediction(any(), any(), any())).thenReturn(stubResponse());

        controller.getRoomPrediction("BuildingX", "RoomY", "hourly");

        verify(predictionService).getRoomPrediction("BuildingX", "RoomY", PredictionRange.HOURLY);
    }

    @Test
    void getRoomPrediction_dailyRange_isParsed() {
        when(predictionService.getRoomPrediction(any(), any(), any())).thenReturn(stubResponse());

        controller.getRoomPrediction("BuildingX", "RoomY", "DAILY");

        verify(predictionService).getRoomPrediction("BuildingX", "RoomY", PredictionRange.DAILY);
    }

    @Test
    void getRoomPrediction_unknownRange_fallsBackToLegacy() {
        when(predictionService.getRoomPrediction(any(), any(), any())).thenReturn(stubResponse());

        controller.getRoomPrediction("BuildingX", "RoomY", "garbage");

        verify(predictionService).getRoomPrediction("BuildingX", "RoomY", PredictionRange.LEGACY);
    }

    @Test
    void getRoomPrediction_withPredictionSlots_returnsThemUnchanged() {
        PredictionSlot slot = new PredictionSlot(LocalDateTime.now().plusHours(1), 5, 20, UtilizationLevel.LOW, 10);
        RoomPredictionResponse withSlots = new RoomPredictionResponse(
                "Gebäude O", "O6.16", 30, "weighted-average",
                LocalDateTime.now(), true, List.of(slot)
        );
        when(predictionService.getRoomPrediction(any(), any(), any())).thenReturn(withSlots);

        RoomPredictionResponse result = controller.getRoomPrediction("Gebäude O", "O6.16", null);

        assertThat(result.predictions()).containsExactly(slot);
    }

    private static RoomPredictionResponse stubResponse() {
        return new RoomPredictionResponse(
                "B", "R", 10, "method", LocalDateTime.now(), false, List.of()
        );
    }
}
