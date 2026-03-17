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
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

  @Mock private PcscReader pcscReader;

  private ParagonIDGen5xxPluginAdapter adapter;
  private Method processReaderMethod;

  @BeforeEach
  void setUp() throws Exception {
    adapter = new ParagonIDGen5xxPluginAdapter(Collections.emptyList());
    processReaderMethod =
        ParagonIDGen5xxPluginAdapter.class.getDeclaredMethod("processReader", PcscReader.class);
    processReaderMethod.setAccessible(true);
    // Note: pcscReader is a mock created via @Mock, but we need it to implement ReaderSpi
    // Actually, @Mock might not support extraInterfaces easily without @Mock(extraInterfaces=...)
    // Let's use manual mock for setUp too if needed, but let's try casting first.
    // Mockito mocks created by @Mock on an interface don't implement other interfaces by default.
  }

  // ── processReader ─────────────────────────────────────────────────────────

  @Test
  void processReader_wrongFirmwareVersion_terminalIgnoredAndDevicesEmpty() throws Exception {
    PcscReader r = mock(PcscReader.class, withSettings().extraInterfaces(ReaderSpi.class));
    when(((ReaderSpi) r).getName()).thenReturn("ASK-RFID GEN5XX CCID 0");

    // Mock transmitControlCommand to return "XYZ", which does not contain "GEN5XX"
    when(r.transmitControlCommand(any(Integer.class), any(byte[].class)))
        .thenReturn(new byte[] {0x00, 'X', 'Y', 'Z'});

    invokeProcessReader(r);

    assertThat(adapter.getDevices()).isEmpty();
  }

  @Test
  void processReader_validReader_addsOneDeviceAnd4Readers() throws Exception {
    PcscReader r = mock(PcscReader.class, withSettings().extraInterfaces(ReaderSpi.class));
    when(((ReaderSpi) r).getName()).thenReturn("ASK-RFID GEN5XX CCID 0");

    when(r.transmitControlCommand(any(Integer.class), any(byte[].class)))
        .thenReturn(new byte[] {0x00, 'G', 'E', 'N', '5', 'X', 'X'});

    invokeProcessReader(r);

    assertThat(adapter.getDevices()).hasSize(1);
    assertThat(adapter.getDevices()).containsKey("ASK-RFID GEN5XX CCID 0");
    assertThat(getReaderSpis()).hasSize(4);
  }

  @Test
  void processReader_twoValidReaders_adds2DevicesAnd8Readers() throws Exception {
    PcscReader r1 = mock(PcscReader.class, withSettings().extraInterfaces(ReaderSpi.class));
    when(((ReaderSpi) r1).getName()).thenReturn("ASK-RFID GEN5XX CCID 0");
    PcscReader r2 = mock(PcscReader.class, withSettings().extraInterfaces(ReaderSpi.class));
    when(((ReaderSpi) r2).getName()).thenReturn("ASK-RFID GEN5XX CCID 1");

    when(r1.transmitControlCommand(any(Integer.class), any(byte[].class)))
        .thenReturn(new byte[] {0x00, 'G', 'E', 'N', '5', 'X', 'X'});
    when(r2.transmitControlCommand(any(Integer.class), any(byte[].class)))
        .thenReturn(new byte[] {0x00, 'G', 'E', 'N', '5', 'X', 'X'});

    invokeProcessReader(r1);
    invokeProcessReader(r2);

    assertThat(adapter.getDevices()).hasSize(2);
    assertThat(getReaderSpis()).hasSize(8);
  }

  // ── searchAvailableReaders ────────────────────────────────────────────────

  @Test
  void searchAvailableReaders_processesInjectedReaders() throws Exception {
    PcscReader r = mock(PcscReader.class, withSettings().extraInterfaces(ReaderSpi.class));
    when(((ReaderSpi) r).getName()).thenReturn("ASK-RFID GEN5XX CCID 0");

    List<PcscReader> injected = new ArrayList<>();
    injected.add(r);
    adapter = new ParagonIDGen5xxPluginAdapter(injected);

    when(r.transmitControlCommand(any(Integer.class), any(byte[].class)))
        .thenReturn(new byte[] {0x00, 'G', 'E', 'N', '5', 'X', 'X'});

    Set<ReaderSpi> readers = adapter.searchAvailableReaders();
    assertThat(readers).hasSize(4);
    assertThat(adapter.getDevices()).hasSize(1);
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
  private Set<?> getReaderSpis() throws Exception {
    Field field = ParagonIDGen5xxPluginAdapter.class.getDeclaredField("readerSpis");
    field.setAccessible(true);
    return (Set<?>) field.get(adapter);
  }
}
