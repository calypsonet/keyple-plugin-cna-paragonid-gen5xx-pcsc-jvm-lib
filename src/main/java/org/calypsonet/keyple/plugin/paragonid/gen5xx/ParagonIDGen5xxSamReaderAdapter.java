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

import static org.calypsonet.keyple.plugin.paragonid.gen5xx.FirmwareCscCommandId.*;

import java.util.Arrays;
import org.eclipse.keyple.core.plugin.CardIOException;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.core.util.HexUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxSamReaderAdapter implements ParagonIDGen5xxSamReader, ReaderSpi {

  private static final Logger logger =
      LoggerFactory.getLogger(ParagonIDGen5xxSamReaderAdapter.class);
  private static final byte T0 = 1;
  private static final byte T1 = 2;
  private static final byte DEFAULT_FIDI_FOR_PPS = (byte) 0x96;

  private final byte slotNumber;
  private final String readerName;
  private final FirmwareCommandSender firmwareCommandSender;

  private String powerOnData;
  private byte innovatronHspByte = 0; // HSP is disabled by default
  private byte iso7816T1Byte = T0; // ISO is always enabled, T=0 by default
  private byte fiDi = DEFAULT_FIDI_FOR_PPS;

  /**
   * Constructs a new {@code ParagonIDGen5xxSamReaderAdapter} instance associated with the specified
   * slot number and card terminal.
   *
   * @param slotNumber The slot number of the card reader (1, 2, 3, or 4).
   * @param rootReaderName The root reader name.
   * @param firmwareCommandSender The firmware command sender associated with this contact reader.
   * @since 1.0.0
   */
  ParagonIDGen5xxSamReaderAdapter(
      byte slotNumber, String rootReaderName, FirmwareCommandSender firmwareCommandSender) {
    this.slotNumber = slotNumber;
    this.firmwareCommandSender = firmwareCommandSender;
    readerName = rootReaderName + " SAM SLOT " + (slotNumber - 1);
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getName() {
    return readerName;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void openPhysicalChannel() throws ReaderIOException, CardIOException {
    byte[] resetCommandParam = new byte[] {slotNumber, innovatronHspByte, iso7816T1Byte};
    powerOnData = null;
    byte[] samResponse =
        firmwareCommandSender.send(new FirmwareCommand(RESET_SAM, resetCommandParam));
    if (samResponse == null || samResponse.length < 3) {
      throw new ReaderIOException(
          "The firmware response to the 'Reset SAM' command is the wrong size. Expected to be greater or equal to 3, but got "
              + (samResponse != null ? samResponse.length : "null"));
    }
    if (logger.isDebugEnabled()) {
      switch (samResponse[0]) {
        case 0x00:
          if (logger.isDebugEnabled()) {
            logger.debug("Data received in Innovatron protocol");
          }
          break;
        case (byte) 0x80:
          if (logger.isDebugEnabled()) {
            logger.debug("Data received in ISO 7816 protocol");
          }
          break;
        case (byte) 0x81:
          if (logger.isDebugEnabled()) {
            logger.debug("Data received in ISO 7816 protocol but writing prohibited");
          }
          break;
        case (byte) 0x82:
          if (logger.isDebugEnabled()) {
            logger.debug("Data received in ISO 7816 protocol but speed is fixed at default speed");
          }
          break;
        default:
          break;
      }
    }
    if (samResponse[0] == (byte) 0xFF) {
      throw new CardIOException("No response received from the SAM after the reset");
    }
    if (samResponse[0] != 0x00
        && samResponse[0] != (byte) 0x80
        && samResponse[0] != (byte) 0x81
        && samResponse[0] != (byte) 0x82) {
      throw new IllegalStateException(
          "Unexpected 'Reset SAM' firmware command status: " + HexUtil.toHex(samResponse[0]));
    }
    if ((samResponse[0] & (byte) 0xF0) == (byte) 0x80) {
      // send PPS in ISO mode
      byte[] commandResponse =
          firmwareCommandSender.send(
              new FirmwareCommand(
                  SET_SAM_BAUDRATE_PPS, new byte[] {(byte) (iso7816T1Byte == T0 ? 0 : 1), fiDi}));
      if (commandResponse == null || commandResponse.length < 1) {
        logger.warn("Empty response received to PPS negotiation command");
      } else if (commandResponse[0] == 0) {
        logger.info("PPS negotiation succeeded");
      } else {
        logger.warn("PPS negotiation failed [status={}]", HexUtil.toHex(commandResponse[0]));
      }
    }
    int atrLength = samResponse.length - 2;
    byte[] atr = new byte[atrLength];
    System.arraycopy(samResponse, 2, atr, 0, atrLength);
    powerOnData = HexUtil.toHex(atr);
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void closePhysicalChannel() {
    powerOnData = null;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public boolean isPhysicalChannelOpen() {
    return powerOnData != null;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public boolean checkCardPresence() {
    return true;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getPowerOnData() {
    return powerOnData;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public byte[] transmitApdu(byte[] apduIn) throws ReaderIOException, CardIOException {
    byte direction = determineDirection(apduIn);
    byte[] samResponse =
        firmwareCommandSender.send(new FirmwareCommand(SEND_TO_SAM, apduIn, slotNumber, direction));

    if (samResponse == null || samResponse.length < 2) {
      throw new ReaderIOException(
          "The firmware response to the 'Send to SAM' command is the wrong size. Expected to be greater or equal to 3, but got "
              + (samResponse != null ? samResponse.length : "null"));
    }
    if (samResponse[0] == 0) {
      return Arrays.copyOfRange(samResponse, 2, samResponse.length);
    }
    throw new CardIOException(
        "Unexpected 'Send to SAM' firmware command status: " + HexUtil.toHex(samResponse[0]));
  }

  /**
   * Determines the direction of the APDU based on its length and Lc value.
   *
   * <p>This information is required by the SEND_TO_SAM command.
   *
   * @param apduIn the input APDU
   * @return the direction of the APDU: 1 - Ingoing 2 - Outgoing 3 - In and Outgoing
   * @throws IllegalArgumentException if the APDU length doesn't match the expected length from Lc
   *     value.
   */
  private byte determineDirection(byte[] apduIn) {
    if (apduIn.length == 4) {
      return 1; // Ingoing
    }
    if (apduIn.length <= 5) {
      return 2; // Outgoing
    }
    // Handling more than 5 bytes in APDU
    int lc = apduIn[4] & 0xFF;
    if (lc + 5 == apduIn.length) {
      return 1; // Ingoing
    }
    if (lc + 6 == apduIn.length) {
      return 3; // In and Outgoing
    }
    throw new IllegalArgumentException("APDU length doesn't match expected length from Lc value");
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public boolean isContactless() {
    return false;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void onUnregister() {
    /* Nothing to do here in this reader */
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void enableInnovatronHsp() {
    innovatronHspByte = 1;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void enableIso7816T1() {
    iso7816T1Byte = T1;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void setFiDiForPpsNegotiation(byte fiDi) {
    this.fiDi = fiDi;
  }
}
