/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.util.HexUtil;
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
  private final ParagonIDGen5xxContactlessReaderAdapter rootReader;

  /**
   * Constructs a new FirmwareCommandSender instance.
   *
   * @param rootReader The adapter for the ParagonIDGen5xxContactlessReader that this sender will
   *     communicate with.
   * @since 1.0.0
   */
  FirmwareCommandSender(ParagonIDGen5xxContactlessReaderAdapter rootReader) {
    this.rootReader = rootReader;
  }

  /**
   * Sends a firmware command to the connected ParagonIDGen5xxContactlessReader and returns the
   * response.
   *
   * @param command The firmware command to send to the reader.
   * @return The response from the reader as a byte array, excluding the status byte.
   * @throws ReaderIOException If there is an error in transmitting the command to the reader.
   */
  byte[] send(FirmwareCommand command) throws ReaderIOException {
    if (logger.isTraceEnabled()) {
      logger.trace("Firmware command: {}", HexUtil.toHex(command.getCommandBytes()));
    }
    byte[] commandResponse = rootReader.transmitControlCommand(command.getCommandBytes());
    if (commandResponse != null && commandResponse.length > 1) {
      byte[] responseData = new byte[commandResponse.length - 1];
      System.arraycopy(commandResponse, 1, responseData, 0, responseData.length);
      if (logger.isTraceEnabled()) {
        logger.trace("Firmware response: {}", HexUtil.toHex(responseData));
      }
      return responseData;
    } else {
      throw new ReaderIOException(
          "Error while transmitting the firmware command: "
              + HexUtil.toHex(command.getCommandBytes()));
    }
  }
}
