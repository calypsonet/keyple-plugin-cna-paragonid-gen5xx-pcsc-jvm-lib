/* **************************************************************************************
 * Copyright (c) 2023 Calypso Networks Association https://www.calypsonet.org/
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

import org.junit.jupiter.api.Test;

class FirmwareCommandTest {

  // SOFTWARE_VERSION: class=0x01, instr=0x01
  // SEND_TO_SAM:      class=0x01, instr=0x14
  // RESET_SAM:        class=0x01, instr=0x13
  // WRITE_CONFIG_EEPROM: class=0x00, instr=0x07

  @Test
  void constructor_withPayload_buildsCorrectBytes() {
    byte[] payload = {0x23, (byte) 0xAB};
    FirmwareCommand cmd = new FirmwareCommand(FirmwareCscCommandId.WRITE_CONFIG_EEPROM, payload);
    assertThat(cmd.getCommandBytes()).isEqualTo(new byte[] {0x00, 0x00, 0x07, 0x23, (byte) 0xAB});
  }

  @Test
  void constructor_withEmptyPayload_buildsThreeByteCommand() {
    FirmwareCommand cmd = new FirmwareCommand(FirmwareCscCommandId.SOFTWARE_VERSION, new byte[0]);
    assertThat(cmd.getCommandBytes()).isEqualTo(new byte[] {0x00, 0x01, 0x01});
  }

  @Test
  void constructor_noPayload_equivalentToEmptyPayload() {
    FirmwareCommand withEmpty =
        new FirmwareCommand(FirmwareCscCommandId.SOFTWARE_VERSION, new byte[0]);
    FirmwareCommand withNone = new FirmwareCommand(FirmwareCscCommandId.SOFTWARE_VERSION);
    assertThat(withNone.getCommandBytes()).isEqualTo(withEmpty.getCommandBytes());
  }

  @Test
  void constructor_samCommand_buildsCorrectBytes() {
    // payload={0x11,0x22}, slot=2, direction=3
    // expected: [0, class, instr, slot, payloadLen+1, pay[0], pay[1], direction]
    FirmwareCommand cmd =
        new FirmwareCommand(
            FirmwareCscCommandId.SEND_TO_SAM, new byte[] {0x11, 0x22}, (byte) 2, (byte) 3);
    assertThat(cmd.getCommandBytes())
        .isEqualTo(new byte[] {0x00, 0x01, 0x14, 0x02, 0x03, 0x11, 0x22, 0x03});
  }

  @Test
  void constructor_samCommand_emptyPayload_buildsCorrectBytes() {
    // [0, class, instr, slot, 0+1=1, direction]
    FirmwareCommand cmd =
        new FirmwareCommand(FirmwareCscCommandId.RESET_SAM, new byte[0], (byte) 1, (byte) 1);
    assertThat(cmd.getCommandBytes()).isEqualTo(new byte[] {0x00, 0x01, 0x13, 0x01, 0x01, 0x01});
  }

  @Test
  void getCommandBytes_returnsClone_mutationDoesNotAffectInternalState() {
    FirmwareCommand cmd = new FirmwareCommand(FirmwareCscCommandId.SOFTWARE_VERSION);
    byte[] first = cmd.getCommandBytes();
    first[0] = (byte) 0xFF; // mutate returned array
    byte[] second = cmd.getCommandBytes();
    assertThat(second[0]).isEqualTo((byte) 0x00); // internal state unchanged
  }

  @Test
  void constructor_allCommandIds_produceCorrectClassAndInstructionBytes() {
    for (FirmwareCscCommandId id : FirmwareCscCommandId.values()) {
      FirmwareCommand cmd = new FirmwareCommand(id);
      byte[] bytes = cmd.getCommandBytes();
      assertThat(bytes[0]).as("protocol byte for %s", id).isEqualTo((byte) 0x00);
      assertThat(bytes[1]).as("class byte for %s", id).isEqualTo(id.getClassByte());
      assertThat(bytes[2]).as("instruction byte for %s", id).isEqualTo(id.getInstructionByte());
    }
  }
}
