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

import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.util.HexUtil;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * This class is responsible for sending firmware commands to a Paragon ID Gen5xx reader.
 *
 * <p>It encapsulates the logic for communicating with the reader and processing the responses.
 *
 * @since 1.0.0
 */
class FirmwareCommandSender {

  private static final Logger logger = LoggerFactory.getLogger(FirmwareCommandSender.class);

  private final PcscReader pcscReader;

  /**
   * Constructs a new FirmwareCommandSender instance.
   *
   * @param pcscReader The PC/SC reader used to transmit control commands.
   * @since 1.0.0
   */
  FirmwareCommandSender(PcscReader pcscReader) {
    this.pcscReader = pcscReader;
  }

  /**
   * Sends a firmware command to the Paragon ID Gen5XX device and returns the response.
   *
   * @param command The firmware command to send to the device.
   * @return The response from the device as a byte array, excluding the status byte.
   * @throws ReaderIOException If there is an error in transmitting the command to the device.
   */
  byte[] send(FirmwareCommand command) throws ReaderIOException {

    byte[] commandBytes = command.getCommandBytes();
    if (logger.isTraceEnabled()) {
      logger.trace(
          "Send [firmwareCommand={}, len={}]", HexUtil.toHex(commandBytes), commandBytes.length);
    }

    // Workaround for the multiple of 64-byte total length issue (likely linked to USB 64-byte
    // packets)
    // Total length = 10 (CCID header) + commandBytes.length
    if ((commandBytes.length + 10) % 64 == 0) {
      if (logger.isTraceEnabled()) {
        logger.trace("Applying length workaround: adding padding byte to multiple of 64");
      }
      byte[] paddedCommand = new byte[commandBytes.length + 1];
      System.arraycopy(commandBytes, 0, paddedCommand, 0, commandBytes.length);
      paddedCommand[commandBytes.length] = 0x00; // Dummy padding byte
      commandBytes = paddedCommand;
    }

    byte[] commandResponse;
    try {
      commandResponse =
          pcscReader.transmitControlCommand(pcscReader.getIoctlCcidEscapeCommandId(), commandBytes);
    } catch (IllegalStateException e) {
      throw new ReaderIOException("An error occurred while transmitting control command", e);
    }
    if (commandResponse != null && commandResponse.length > 1) {
      byte[] responseData = new byte[commandResponse.length - 1];
      System.arraycopy(commandResponse, 1, responseData, 0, responseData.length);
      if (logger.isTraceEnabled()) {
        logger.trace("Receive [firmwareResponse={}]", HexUtil.toHex(responseData));
      }
      return responseData;
    } else {
      throw new ReaderIOException(
          "Failed to transmit the firmware command: " + HexUtil.toHex(command.getCommandBytes()));
    }
  }
}
