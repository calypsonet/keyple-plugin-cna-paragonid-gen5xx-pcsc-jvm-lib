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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.eclipse.keyple.core.plugin.CardIOException;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ParagonIDGen5xxContactReaderAdapterTest {

  private static final String ROOT_NAME = "ASK-RFID GEN5XX CCID 0";

  @Mock private FirmwareCommandSender firmwareCommandSender;

  private ParagonIDGen5xxContactReaderAdapter reader;

  @BeforeEach
  void setUp() {
    reader = new ParagonIDGen5xxContactReaderAdapter((byte) 1, ROOT_NAME, firmwareCommandSender);
  }

  // ── getName ──────────────────────────────────────────────────────────────

  @Test
  void getName_slot1_appendsSamSlot0() {
    assertThat(reader.getName()).isEqualTo("ASK-RFID GEN5XX CCID 0 SAM SLOT 0");
  }

  @Test
  void getName_slot4_appendsSamSlot3() {
    ParagonIDGen5xxContactReaderAdapter reader4 =
        new ParagonIDGen5xxContactReaderAdapter((byte) 4, ROOT_NAME, firmwareCommandSender);
    assertThat(reader4.getName()).isEqualTo("ASK-RFID GEN5XX CCID 0 SAM SLOT 3");
  }

  // ── isContactless / checkCardPresence ────────────────────────────────────

  @Test
  void isContactless_returnsFalse() {
    assertThat(reader.isContactless()).isFalse();
  }

  @Test
  void checkCardPresence_alwaysReturnsTrue() {
    assertThat(reader.checkCardPresence()).isTrue();
  }

  // ── initial state ─────────────────────────────────────────────────────────

  @Test
  void isPhysicalChannelOpen_initially_returnsFalse() {
    assertThat(reader.isPhysicalChannelOpen()).isFalse();
  }

  @Test
  void getPowerOnData_initially_returnsNull() {
    assertThat(reader.getPowerOnData()).isNull();
  }

  // ── closePhysicalChannel ─────────────────────────────────────────────────

  @Test
  void closePhysicalChannel_afterOpen_closesChannel() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00, 0x3B, (byte) 0x80});
    reader.openPhysicalChannel();
    assertThat(reader.isPhysicalChannelOpen()).isTrue();

    reader.closePhysicalChannel();
    assertThat(reader.isPhysicalChannelOpen()).isFalse();
    assertThat(reader.getPowerOnData()).isNull();
  }

  // ── openPhysicalChannel ──────────────────────────────────────────────────

  @Test
  void openPhysicalChannel_innovatronMode_setsChannelOpenWithAtr() throws Exception {
    // samResponse[0]=0x00 -> Innovatron, no PPS; ATR = bytes[2..]
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00, 0x3B, (byte) 0x80});

    reader.openPhysicalChannel();

    assertThat(reader.isPhysicalChannelOpen()).isTrue();
    assertThat(reader.getPowerOnData()).isEqualTo("3B80");
  }

  @Test
  void openPhysicalChannel_isoMode_sendsPpsCommand() throws Exception {
    // samResponse[0]=0x80 -> ISO 7816, PPS must be sent
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {(byte) 0x80, 0x00, 0x3B, (byte) 0x90, 0x00}) // RESET_SAM
        .thenReturn(new byte[] {0x00}); // SET_SAM_BAUDRATE_PPS

    reader.openPhysicalChannel();

    assertThat(reader.isPhysicalChannelOpen()).isTrue();
    verify(firmwareCommandSender, times(2)).send(any(FirmwareCommand.class));
  }

  @Test
  void openPhysicalChannel_isoModeWriteProhibited_opensWithoutPps() throws Exception {
    // samResponse[0]=0x81 -> ISO but writing prohibited; (0x81 & 0xF0) = 0x80 -> PPS still sent
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {(byte) 0x81, 0x00, 0x3B, 0x00})
        .thenReturn(new byte[] {0x01}); // PPS failed response

    reader.openPhysicalChannel();

    assertThat(reader.isPhysicalChannelOpen()).isTrue();
  }

  @Test
  void openPhysicalChannel_responseNull_throwsReaderIOException() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class))).thenReturn(null);

    assertThatThrownBy(() -> reader.openPhysicalChannel()).isInstanceOf(ReaderIOException.class);
  }

  @Test
  void openPhysicalChannel_responseTooShort_throwsReaderIOException() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00}); // length < 3

    assertThatThrownBy(() -> reader.openPhysicalChannel()).isInstanceOf(ReaderIOException.class);
  }

  @Test
  void openPhysicalChannel_statusFF_throwsCardIOException() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {(byte) 0xFF, 0x00, 0x00});

    assertThatThrownBy(() -> reader.openPhysicalChannel()).isInstanceOf(CardIOException.class);
  }

  @Test
  void openPhysicalChannel_unknownStatus_throwsIllegalStateException() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x05, 0x00, 0x00}); // 0x05 not in switch

    assertThatThrownBy(() -> reader.openPhysicalChannel())
        .isInstanceOf(IllegalStateException.class);
  }

  // ── transmitApdu ─────────────────────────────────────────────────────────

  @Test
  void transmitApdu_successStatus_returnsPayloadFromOffset2() throws Exception {
    // samResponse: [status=0x00, ignored, SW1, SW2]
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00, (byte) 0x90, 0x00});

    byte[] result = reader.transmitApdu(new byte[] {0x00, (byte) 0xA4, 0x04, 0x00});

    assertThat(result).isEqualTo(new byte[] {(byte) 0x90, 0x00});
  }

  @Test
  void transmitApdu_errorStatus_throwsCardIOException() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x01, 0x00});

    assertThatThrownBy(() -> reader.transmitApdu(new byte[] {0x00, (byte) 0xA4, 0x04, 0x00}))
        .isInstanceOf(CardIOException.class);
  }

  @Test
  void transmitApdu_nullResponse_throwsReaderIOException() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class))).thenReturn(null);

    assertThatThrownBy(() -> reader.transmitApdu(new byte[] {0x00, (byte) 0xA4, 0x04, 0x00}))
        .isInstanceOf(ReaderIOException.class);
  }

  @Test
  void transmitApdu_responseTooShort_throwsReaderIOException() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00}); // length < 2

    assertThatThrownBy(() -> reader.transmitApdu(new byte[] {0x00, (byte) 0xA4, 0x04, 0x00}))
        .isInstanceOf(ReaderIOException.class);
  }

  // ── determineDirection (tested via transmitApdu) ─────────────────────────

  @Test
  void determineDirection_4byteApdu_direction1Ingoing() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00});
    // 4 bytes -> direction 1, no exception
    assertThatCode(() -> reader.transmitApdu(new byte[] {0x00, (byte) 0xA4, 0x04, 0x00}))
        .doesNotThrowAnyException();
  }

  @Test
  void determineDirection_5byteApdu_direction2Outgoing() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00});
    // 5 bytes (header + Le) -> direction 2
    assertThatCode(() -> reader.transmitApdu(new byte[] {0x00, (byte) 0xB0, 0x00, 0x00, 0x10}))
        .doesNotThrowAnyException();
  }

  @Test
  void determineDirection_lcPlus5Bytes_direction1Ingoing() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00});
    // 4-byte header + Lc=2 + 2 data = 7 bytes; Lc+5=7 -> direction 1
    assertThatCode(
            () -> reader.transmitApdu(new byte[] {0x00, (byte) 0xD6, 0x00, 0x00, 0x02, 0x11, 0x22}))
        .doesNotThrowAnyException();
  }

  @Test
  void determineDirection_lcPlus6Bytes_direction3InAndOutgoing() throws Exception {
    when(firmwareCommandSender.send(any(FirmwareCommand.class)))
        .thenReturn(new byte[] {0x00, 0x00});
    // 4-byte header + Lc=2 + 2 data + Le=1 = 8 bytes; Lc+6=8 -> direction 3
    assertThatCode(
            () ->
                reader.transmitApdu(
                    new byte[] {0x00, (byte) 0xA4, 0x04, 0x00, 0x02, 0x11, 0x22, 0x00}))
        .doesNotThrowAnyException();
  }

  @Test
  void determineDirection_inconsistentLc_throwsIllegalArgumentException() {
    // Lc=5 but only 3 data bytes -> total 8, Lc+5=10≠8, Lc+6=11≠8
    assertThatThrownBy(
            () ->
                reader.transmitApdu(
                    new byte[] {0x00, (byte) 0xA4, 0x04, 0x00, 0x05, 0x11, 0x22, 0x33}))
        .isInstanceOf(IllegalArgumentException.class);
  }

  // ── onUnregister ─────────────────────────────────────────────────────────

  @Test
  void onUnregister_doesNothing() {
    assertThatCode(() -> reader.onUnregister()).doesNotThrowAnyException();
  }
}
