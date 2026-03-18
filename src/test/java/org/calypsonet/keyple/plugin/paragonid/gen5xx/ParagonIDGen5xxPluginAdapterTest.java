/* **************************************************************************************
 * Copyright (c) 2026 Calypso Networks Association https://www.calypsonet.org/
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * See the NOTICE file(s) distributed with this work for additional information
 * regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License 2.0 which is available at http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.keyple.core.plugin.AutonomousObservablePluginApi;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * Tests for {@link ParagonIDGen5xxPluginAdapter}.
 *
 * <p>The private {@code processReader} method is invoked via reflection.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ParagonIDGen5xxPluginAdapterTest {

  @Mock private AutonomousObservablePluginApi callback;

  private ParagonIDGen5xxPluginAdapter adapter;
  private Method processReaderMethod;

  @BeforeEach
  void setUp() throws Exception {
    adapter = new ParagonIDGen5xxPluginAdapter(Collections.emptyList());
    adapter.setCallback(callback);
    processReaderMethod =
        ParagonIDGen5xxPluginAdapter.class.getDeclaredMethod("processReader", PcscReader.class);
    processReaderMethod.setAccessible(true);
  }

  // ── processReader ─────────────────────────────────────────────────────────

  @Test
  void processReader_wrongFirmwareVersion_terminalIgnoredAndDevicesEmpty() throws Exception {
    PcscReader r = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", new byte[] {0x00, 'X', 'Y', 'Z'});

    invokeProcessReader(r);

    assertThat(adapter.getDevices()).isEmpty();
    assertThat(getAllReaderSpis()).isEmpty();
  }

  @Test
  void processReader_validReader_addsOneDeviceAnd4Readers() throws Exception {
    PcscReader r = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", gen5xxFirmwareResponse());

    invokeProcessReader(r);

    assertThat(adapter.getDevices()).hasSize(1).containsKey("ASK-RFID GEN5XX CCID 0");
    assertThat(getAllReaderSpis()).hasSize(4);
  }

  @Test
  void processReader_twoValidReaders_adds2DevicesAnd8Readers() throws Exception {
    PcscReader r1 = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", gen5xxFirmwareResponse());
    PcscReader r2 = mockGen5xxReader("ASK-RFID GEN5XX CCID 1", gen5xxFirmwareResponse());

    invokeProcessReader(r1);
    invokeProcessReader(r2);

    assertThat(adapter.getDevices()).hasSize(2);
    assertThat(getAllReaderSpis()).hasSize(8);
  }

  // ── searchAvailableReaders ────────────────────────────────────────────────

  @Test
  void searchAvailableReaders_processesInjectedReaders() throws Exception {
    PcscReader r = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", gen5xxFirmwareResponse());
    adapter = new ParagonIDGen5xxPluginAdapter(List.of(r));
    adapter.setCallback(callback);

    Set<ReaderSpi> readers = adapter.searchAvailableReaders();

    assertThat(readers).hasSize(4);
    assertThat(adapter.getDevices()).hasSize(1);
  }

  // ── refresh ───────────────────────────────────────────────────────────────

  @Test
  void refresh_newReader_notifiesOnReaderConnectedWith4SamReaders() throws Exception {
    PcscReader r = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", gen5xxFirmwareResponse());

    adapter.refresh(List.of(r));

    ArgumentCaptor<Set<ReaderSpi>> captor = ArgumentCaptor.forClass(Set.class);
    verify(callback).onReaderConnected(captor.capture());
    assertThat(captor.getValue()).hasSize(4);
    assertThat(adapter.getDevices()).hasSize(1);
  }

  @Test
  void refresh_disconnectOneOfTwoReaders_removesOnly4SamReadersOfDisconnectedReader()
      throws Exception {
    PcscReader r1 = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", gen5xxFirmwareResponse());
    PcscReader r2 = mockGen5xxReader("ASK-RFID GEN5XX CCID 1", gen5xxFirmwareResponse());

    // Initial state: two readers connected.
    adapter.refresh(List.of(r1, r2));

    // R2 disconnects — only R1 remains. R1's SAM readers must be preserved.
    adapter.refresh(List.of(r1));

    ArgumentCaptor<Set<String>> disconnectCaptor = ArgumentCaptor.forClass(Set.class);
    verify(callback).onReaderDisconnected(disconnectCaptor.capture());
    Set<String> removedNames = disconnectCaptor.getValue();
    assertThat(removedNames).hasSize(4);
    assertThat(removedNames)
        .allMatch(name -> name.startsWith("ASK-RFID GEN5XX CCID 1 SAM SLOT"));

    // R1's device is still known to the plugin.
    assertThat(adapter.getDevices()).hasSize(1).containsKey("ASK-RFID GEN5XX CCID 0");
    assertThat(getAllReaderSpis()).hasSize(4);
  }

  @Test
  void refresh_reconnectDisconnectedReader_addsIts4SamReaders() throws Exception {
    PcscReader r1 = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", gen5xxFirmwareResponse());
    PcscReader r2 = mockGen5xxReader("ASK-RFID GEN5XX CCID 1", gen5xxFirmwareResponse());

    adapter.refresh(List.of(r1, r2));
    adapter.refresh(List.of(r1)); // R2 disconnects
    adapter.refresh(List.of(r1, r2)); // R2 reconnects

    ArgumentCaptor<Set<ReaderSpi>> connectCaptor = ArgumentCaptor.forClass(Set.class);
    // onReaderConnected called twice: first for initial [r1,r2], then for [r2] reconnect.
    verify(callback, org.mockito.Mockito.times(2)).onReaderConnected(connectCaptor.capture());
    List<Set<ReaderSpi>> allConnected = connectCaptor.getAllValues();
    // Second call is the reconnect — 4 SAM readers for R2.
    assertThat(allConnected.get(1)).hasSize(4);
    assertThat(allConnected.get(1))
        .allMatch(
            spi ->
                ((ReaderSpi) spi).getName().startsWith("ASK-RFID GEN5XX CCID 1 SAM SLOT"));

    assertThat(adapter.getDevices()).hasSize(2);
  }

  @Test
  void refresh_unchangedReaders_noCallbacksInvoked() throws Exception {
    PcscReader r = mockGen5xxReader("ASK-RFID GEN5XX CCID 0", gen5xxFirmwareResponse());

    adapter.refresh(List.of(r)); // adds r
    org.mockito.Mockito.clearInvocations(callback);

    adapter.refresh(List.of(r)); // same reader — nothing changes

    org.mockito.Mockito.verifyNoInteractions(callback);
  }

  // ── getDevices ────────────────────────────────────────────────────────────

  @Test
  void getDevices_returnsUnmodifiableMap() {
    assertThatThrownBy(() -> adapter.getDevices().put("key", null))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void getDevices_initiallyEmpty() {
    assertThat(adapter.getDevices()).isEmpty();
  }

  // ── getName ───────────────────────────────────────────────────────────────

  @Test
  void getName_returnsPluginConstantName() {
    assertThat(adapter.getName()).isEqualTo(ParagonIDGen5xxConstants.PLUGIN_NAME);
  }

  // ── onUnregister ──────────────────────────────────────────────────────────

  @Test
  void onUnregister_doesNothing() {
    adapter.onUnregister(); // must not throw
  }

  // ── helpers ───────────────────────────────────────────────────────────────

  private PcscReader mockGen5xxReader(String name, byte[] firmwareResponse) throws Exception {
    PcscReader r = mock(PcscReader.class, withSettings().extraInterfaces(ReaderSpi.class));
    when(((ReaderSpi) r).getName()).thenReturn(name);
    when(r.transmitControlCommand(any(Integer.class), any(byte[].class)))
        .thenReturn(firmwareResponse);
    return r;
  }

  private static byte[] gen5xxFirmwareResponse() {
    return new byte[] {0x00, 'G', 'E', 'N', '5', 'X', 'X'};
  }

  private void invokeProcessReader(PcscReader r) throws Exception {
    try {
      processReaderMethod.invoke(adapter, r);
    } catch (InvocationTargetException e) {
      Throwable cause = e.getCause();
      if (cause instanceof RuntimeException) throw (RuntimeException) cause;
      if (cause instanceof Exception) throw (Exception) cause;
      throw e;
    }
  }

  @SuppressWarnings("unchecked")
  private Set<ReaderSpi> getAllReaderSpis() throws Exception {
    Field field =
        ParagonIDGen5xxPluginAdapter.class.getDeclaredField("readerSpisByTerminal");
    field.setAccessible(true);
    Map<String, Set<ReaderSpi>> map = (Map<String, Set<ReaderSpi>>) field.get(adapter);
    Set<ReaderSpi> all = new java.util.HashSet<>();
    for (Set<ReaderSpi> spis : map.values()) {
      all.addAll(spis);
    }
    return all;
  }
}
