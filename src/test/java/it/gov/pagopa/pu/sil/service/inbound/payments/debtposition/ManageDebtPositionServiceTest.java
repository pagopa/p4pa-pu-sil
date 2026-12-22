package it.gov.pagopa.pu.sil.service.inbound.payments.debtposition;

import it.gov.pagopa.pu.debtpositions.dto.generated.DebtPositionDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.ManageDebtPositionDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.MixedDebtPositionDTO;
import it.gov.pagopa.pu.sil.connector.debtpositions.DebtPositionService;
import it.gov.pagopa.pu.sil.connector.workflow.service.WorkflowService;
import it.gov.pagopa.pu.sil.exception.WorkflowErrorException;
import it.gov.pagopa.pu.sil.utils.ErrorCodeConstants;
import it.gov.pagopa.pu.sil.utils.TestUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.jemos.podam.api.PodamFactory;

import java.util.List;

import static it.gov.pagopa.pu.sil.utils.Constants.WORKFLOW_STATUS_COMPLETED_VALUE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManageDebtPositionServiceTest {

  @InjectMocks
  private ManageDebtPositionService manageDebtPositionService;

  @Mock
  private DebtPositionService debtPositionServiceMock;
  @Mock
  private WorkflowService workflowServiceMock;

  private final PodamFactory podamFactory = TestUtils.getPodamFactory();

  //region: createSyncedDebtPositions
  @Test
  void testCreateSyncedDebtPositions_AllSuccessfully() {
    // Arrange
    DebtPositionDTO debtPosition1 = new DebtPositionDTO();
    debtPosition1.setDebtPositionId(1L);
    DebtPositionDTO debtPosition2 = new DebtPositionDTO();
    debtPosition2.setDebtPositionId(2L);

    when(debtPositionServiceMock.createDebtPosition(any(DebtPositionDTO.class), anyString()))
      .thenReturn(Pair.of(debtPosition1, "workflow1"))
      .thenReturn(Pair.of(debtPosition2, "workflow2"));

    when(workflowServiceMock.waitWorkflowCompletion(anyString(), anyInt(), anyInt(), anyString()))
      .thenReturn(WORKFLOW_STATUS_COMPLETED_VALUE);

    // Act
    List<DebtPositionDTO> result = manageDebtPositionService.createDebtPositions(
      List.of(debtPosition1, debtPosition2), "accessToken");

    // Assert
    assertEquals(2, result.size());
  }

  @Test
  void testCreateDebtPositions_SomeFailedToSync() {
    // Arrange
    DebtPositionDTO debtPosition1 = new DebtPositionDTO();
    debtPosition1.setDebtPositionId(1L);
    DebtPositionDTO debtPosition2 = new DebtPositionDTO();
    debtPosition2.setDebtPositionId(2L);

    when(debtPositionServiceMock.createDebtPosition(any(DebtPositionDTO.class), anyString()))
      .thenReturn(Pair.of(debtPosition1, "workflow1"))
      .thenReturn(Pair.of(debtPosition2, "workflow2"));

    when(workflowServiceMock.waitWorkflowCompletion(eq("workflow1"), anyInt(), anyInt(), anyString()))
      .thenReturn(WORKFLOW_STATUS_COMPLETED_VALUE);
    when(workflowServiceMock.waitWorkflowCompletion(eq("workflow2"), anyInt(), anyInt(), anyString()))
      .thenReturn("FAILED");

    // Act
    List<DebtPositionDTO> debtPositionDTOList = List.of(debtPosition1, debtPosition2);
    WorkflowErrorException exception = Assertions.assertThrows(WorkflowErrorException.class, () -> manageDebtPositionService.createDebtPositions(
      debtPositionDTOList, "accessToken"));

    // Assert
    assertEquals(ErrorCodeConstants.ERROR_CODE_SYNC_ERROR, exception.getCode());
    assertEquals("Error synchronizing debt positions", exception.getMessage());
    assertEquals("errore sincronizzando le posizioni debitorie", exception.getSilFaultCustomMessage());
  }
  //endregion

  //region: manageDebtPositionInstallments
  @Test
  void testManageDebtPositionInstallments_Ok() {
    long debtPositionId = 1L;
    ManageDebtPositionDTO manageDebtPositionDTO = podamFactory.manufacturePojo(ManageDebtPositionDTO.class);
    DebtPositionDTO debtPosition = podamFactory.manufacturePojo(DebtPositionDTO.class);

    when(debtPositionServiceMock.manageDebtPositionInstallments(debtPositionId, manageDebtPositionDTO, "accessToken"))
      .thenReturn(Pair.of(debtPosition, "workflow1"));

    when(workflowServiceMock.waitWorkflowCompletion(eq("workflow1"), anyInt(), anyInt(), eq("accessToken")))
      .thenReturn(WORKFLOW_STATUS_COMPLETED_VALUE);

    DebtPositionDTO response = manageDebtPositionService.manageDebtPositionInstallments(debtPositionId, manageDebtPositionDTO, "accessToken");

    Assertions.assertEquals(debtPosition, response);
  }

  @Test
  void testManageDebtPositionInstallments_Ko() {
    long debtPositionId = 1L;
    ManageDebtPositionDTO manageDebtPositionDTO = podamFactory.manufacturePojo(ManageDebtPositionDTO.class);
    DebtPositionDTO debtPosition = podamFactory.manufacturePojo(DebtPositionDTO.class);

    when(debtPositionServiceMock.manageDebtPositionInstallments(debtPositionId, manageDebtPositionDTO, "accessToken"))
      .thenReturn(Pair.of(debtPosition, "workflow1"));

    when(workflowServiceMock.waitWorkflowCompletion(eq("workflow1"), anyInt(), anyInt(), eq("accessToken")))
      .thenReturn("FAILED");

    WorkflowErrorException exception = Assertions.assertThrows(WorkflowErrorException.class,
      () -> manageDebtPositionService.manageDebtPositionInstallments(debtPositionId, manageDebtPositionDTO, "accessToken"));

    assertEquals(ErrorCodeConstants.ERROR_CODE_SYNC_ERROR, exception.getCode());
    assertEquals("Error synchronizing debt positions", exception.getMessage());
    assertEquals("errore sincronizzando le posizioni debitorie", exception.getSilFaultCustomMessage());
  }
  //endregion

  //region: createMixedDebtPositions
  @Test
  void testCreateMixedDebtPositions_AllSuccessfully() {
    // Arrange
    MixedDebtPositionDTO mixedDebtPosition1 = new MixedDebtPositionDTO();
    MixedDebtPositionDTO mixedDebtPosition2 = new MixedDebtPositionDTO();

    DebtPositionDTO debtPosition1 = new DebtPositionDTO();
    debtPosition1.setDebtPositionId(1L);
    DebtPositionDTO debtPosition2 = new DebtPositionDTO();
    debtPosition2.setDebtPositionId(2L);

    when(debtPositionServiceMock.createMixedDebtPosition(any(MixedDebtPositionDTO.class), anyString()))
      .thenReturn(Pair.of(debtPosition1, "workflow1"))
      .thenReturn(Pair.of(debtPosition2, "workflow2"));

    when(workflowServiceMock.waitWorkflowCompletion(anyString(), anyInt(), anyInt(), anyString()))
      .thenReturn(WORKFLOW_STATUS_COMPLETED_VALUE);

    // Act
    List<DebtPositionDTO> result = manageDebtPositionService.createMixedDebtPositions(
      List.of(mixedDebtPosition1, mixedDebtPosition2), "accessToken");

    // Assert
    assertEquals(2, result.size());
    assertEquals(1L, result.get(0).getDebtPositionId());
    assertEquals(2L, result.get(1).getDebtPositionId());
  }

  @Test
  void testCreateMixedDebtPositions_SomeFailedToSync() {
    // Arrange
    MixedDebtPositionDTO mixedDebtPosition1 = new MixedDebtPositionDTO();
    MixedDebtPositionDTO mixedDebtPosition2 = new MixedDebtPositionDTO();

    DebtPositionDTO debtPosition1 = new DebtPositionDTO();
    debtPosition1.setDebtPositionId(1L);
    DebtPositionDTO debtPosition2 = new DebtPositionDTO();
    debtPosition2.setDebtPositionId(2L);

    when(debtPositionServiceMock.createMixedDebtPosition(any(MixedDebtPositionDTO.class), anyString()))
      .thenReturn(Pair.of(debtPosition1, "workflow1"))
      .thenReturn(Pair.of(debtPosition2, "workflow2"));

    when(workflowServiceMock.waitWorkflowCompletion(eq("workflow1"), anyInt(), anyInt(), anyString()))
      .thenReturn(WORKFLOW_STATUS_COMPLETED_VALUE);
    when(workflowServiceMock.waitWorkflowCompletion(eq("workflow2"), anyInt(), anyInt(), anyString()))
      .thenReturn("FAILED");

    // Act
    List<MixedDebtPositionDTO> mixedDebtPositionDTOList = List.of(mixedDebtPosition1, mixedDebtPosition2);
    WorkflowErrorException exception = Assertions.assertThrows(WorkflowErrorException.class, () -> manageDebtPositionService.createMixedDebtPositions(
      mixedDebtPositionDTOList, "accessToken"));

    // Assert
    assertEquals(ErrorCodeConstants.ERROR_CODE_SYNC_ERROR, exception.getCode());
    assertEquals("Error synchronizing debt positions", exception.getMessage());
    assertEquals("errore sincronizzando le posizioni debitorie", exception.getSilFaultCustomMessage());
  }
  //endregion
}
