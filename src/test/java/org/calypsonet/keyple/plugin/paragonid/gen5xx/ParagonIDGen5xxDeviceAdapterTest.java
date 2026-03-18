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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.io.IOException;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests for {@link ParagonIDGen5xxDeviceAdapter}.
 *
 * <p>The {@link FirmwareCommandSender} is not mocked here: tests go through the full chain (adapter
 * -> FirmwareCommandSender -> transmitControlCommand -> PcscReader).
 *
 * <p>Reminder of the FirmwareCommandSender.send() contract: the raw response from
 * pcscReader.transmitControlCommand() must have at least 2 bytes; the first byte is stripped and
 * the remaining bytes are returned to the caller.
 */
@ExtendWith(MockitoExtension.class)
class ParagonIDGen5xxDeviceAdapterTest {

  private static final String TERMINAL_NAME = "ASK-RFID GEN5XX CCID 0";
  private static final int IOCTL_CODE = 0x42;

  private PcscReader pcscReader;
  private ParagonIDGen5xxDeviceAdapter adapter;

  @BeforeEach
  void setUp() {
    pcscReader = mock(PcscReader.class, withSettings().extraInterfaces(ReaderSpi.class));
    lenient().when(((ReaderSpi) pcscReader).getName()).thenReturn(TERMINAL_NAME);
    lenient().when(pcscReader.getIoctlCcidEscapeCommandId()).thenReturn(IOCTL_CODE);
    adapter = new ParagonIDGen5xxDeviceAdapter(pcscReader);
  }

  // ── constructor ───────────────────────────────────────────────────────────

  @Test
  void constructor_nullReader_throwsNullPointerException() {
    assertThatThrownBy(() -> new ParagonIDGen5xxDeviceAdapter(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void getName_returnsTerminalName() {
    assertThat(adapter.getName()).isEqualTo(TERMINAL_NAME);
  }

  // ── transmitControlCommand ────────────────────────────────────────────────

  @Test
  void transmitControlCommand_success_returnsResponse() throws Exception {
    byte[] expected = {0x01, 0x02};
    when(pcscReader.transmitControlCommand(anyInt(), any())).thenReturn(expected);

    byte[] result = adapter.transmitControlCommand(new byte[] {0x00, 0x01, 0x01});

    assertThat(result).isEqualTo(expected);
  }

  @Test
  void transmitControlCommand_readerThrows_throwsReaderIOException() throws Exception {
    when(pcscReader.transmitControlCommand(anyInt(), any()))
        .thenThrow(new IllegalStateException("error"));

    assertThatThrownBy(() -> adapter.transmitControlCommand(new byte[] {0x00, 0x01, 0x01}))
        .isInstanceOf(ReaderIOException.class);
  }

  @Test
  void transmitControlCommand_nullCommand_throwsIllegalArgumentException() {
    assertThatThrownBy(() -> adapter.transmitControlCommand(null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  // ── readFirmwareVersion ───────────────────────────────────────────────────

  @Test
  void readFirmwareVersion_success_returnsAsciiString() throws Exception {
    // FirmwareCommandSender strips byte[0]; bytes[1..] become the firmware string
    when(pcscReader.transmitControlCommand(anyInt(), any()))
        .thenReturn(new byte[] {0x00, 'G', 'E', 'N', '5', 'X', 'X'});

    assertThat(adapter.readFirmwareVersion()).isEqualTo("GEN5XX");
  }

  @Test
  void readFirmwareVersion_readerFails_throwsIOException() throws Exception {
    when(pcscReader.transmitControlCommand(anyInt(), any()))
        .thenThrow(new IllegalStateException("error"));

    assertThatThrownBy(() -> adapter.readFirmwareVersion()).isInstanceOf(IOException.class);
  }

  // ── readCcidSerialNumber (readFromEeprom) ─────────────────────────────────

  @Test
  void readCcidSerialNumber_success_returns8Bytes() throws Exception {
    // Each EEPROM read: FirmwareCommandSender strips byte[0]; result[i] = byte[1] of stripped resp
    // So raw response must be at least 3 bytes: [ctrl_ok, eeprom_status, eeprom_value]
    when(pcscReader.transmitControlCommand(anyInt(), any()))
        .thenReturn(new byte[] {0x00, 0x00, 0x42});

    byte[] serial = adapter.readCcidSerialNumber();

    assertThat(serial).hasSize(8);
    assertThat(serial).containsOnly((byte) 0x42);
  }

  @Test
  void readCcidSerialNumber_responseTooShort_throwsIOException() throws Exception {
    // FirmwareCommandSender strips byte[0] -> firmwareResponse = [0x00] (length 1 < 2)
    // transmitControlCommand returning [0x00, 0x00] means stripped is [0x00], len 1.
    when(pcscReader.transmitControlCommand(anyInt(), any())).thenReturn(new byte[] {0x00, 0x00});

    assertThatThrownBy(() -> adapter.readCcidSerialNumber())
        .isInstanceOf(IOException.class)
        .hasMessageContaining("Bad length");
  }

  // ── writeCcidSerialNumber (writeToEeprom) ─────────────────────────────────

  @Test
  void writeCcidSerialNumber_success_noException() throws Exception {
    // FirmwareCommandSender strips byte[0] -> firmwareResponse = [0x01] (status = success)
    when(pcscReader.transmitControlCommand(anyInt(), any())).thenReturn(new byte[] {0x00, 0x01});

    adapter.writeCcidSerialNumber(new byte[] {1, 2, 3, 4, 5, 6, 7, 8});
  }

  @Test
  void writeCcidSerialNumber_badStatus_throwsIOException() throws Exception {
    // firmwareResponse[0] = 0x00 ≠ 1 -> failure
    when(pcscReader.transmitControlCommand(anyInt(), any())).thenReturn(new byte[] {0x00, 0x00});

    assertThatThrownBy(() -> adapter.writeCcidSerialNumber(new byte[] {1, 2, 3, 4, 5, 6, 7, 8}))
        .isInstanceOf(IOException.class)
        .hasMessageContaining("Invalid execution status");
  }

  @Test
  void writeCcidSerialNumber_wrongLength_throwsIllegalArgumentException() {
    assertThatThrownBy(() -> adapter.writeCcidSerialNumber(new byte[] {1, 2, 3}))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void writeCcidSerialNumber_null_throwsIllegalArgumentException() {
    assertThatThrownBy(() -> adapter.writeCcidSerialNumber(null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  // ── getFirmwareCommandSender ──────────────────────────────────────────────

  @Test
  void getFirmwareCommandSender_returnsNonNull() {
    assertThat(adapter.getFirmwareCommandSender()).isNotNull();
  }
}
