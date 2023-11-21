/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

import static com.sncf.keyple.plugin.paragonid.gen5xx.FirmwareCscInstruction.*;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.eclipse.keyple.core.plugin.CardIOException;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.core.util.HexUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxContactReaderAdapter implements ParagonIDGen5xxContactReader, ReaderSpi {
  private static final Logger logger =
      LoggerFactory.getLogger(ParagonIDGen5xxContactReaderAdapter.class);
  private final byte slotNumber;
  private final String readerName;

  private final FirmwareCommandSender firmwareCommandSender;
  private String powerOnData;

  /**
   * Constructs a new {@code IalContactReaderAdapter} instance associated with the specified slot
   * number and card terminal.
   *
   * @param slotNumber The slot number of the card reader (1, 2, 3, or 4).
   * @param rootReaderName The root reader name.
   * @param firmwareCommandSender The contactless reader associated with this contact reader.
   * @throws IllegalArgumentException if the slot number is invalid (not 1, 2, 3, or 4).
   * @since 1.0.0
   */
  ParagonIDGen5xxContactReaderAdapter(
      byte slotNumber, String rootReaderName, FirmwareCommandSender firmwareCommandSender) {
    this.slotNumber = slotNumber;
    this.firmwareCommandSender = firmwareCommandSender;
    readerName =
        "PARAGON ID GEN5XXX " + getSlotIndex(rootReaderName) + " SAM SLOT " + (slotNumber - 1);
  }

  private String getSlotIndex(String readerName) {
    // Regular expression to match the slot index at the end of the reader name
    String regex = "\\s(\\d+)\\s*$";
    Pattern pattern = Pattern.compile(regex);
    Matcher matcher = pattern.matcher(readerName);

    if (matcher.find()) {
      // Return the captured group (slot index)
      return matcher.group(1);
    } else {
      throw new IllegalStateException("Invalid PC/SC reader name: " + readerName);
    }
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

  @Override
  public void openPhysicalChannel() throws ReaderIOException, CardIOException {
    byte[] resetCommandParam = new byte[] {slotNumber, 0, 1};
    powerOnData = null;
    byte[] samResponse =
        firmwareCommandSender.send(new FirmwareCommand(RESET_SAM, resetCommandParam));
    if (samResponse == null || samResponse.length < 3) {
      throw new ReaderIOException("Bad response to RESET command");
    }
    if (logger.isDebugEnabled()) {
      switch (samResponse[0]) {
        case 0x00:
          logger.debug("Data received in Innovatron protocol");
          break;
        case (byte) 0x80:
          logger.debug("Data received in ISO 7816 protocol");
          break;
        case (byte) 0x81:
          logger.debug("Data received in ISO 7816 protocol but writing prohibited");
          break;
        case (byte) 0x82:
          logger.debug("Data received in ISO 7816 protocol but speed is fixed at default speed");
          break;
        case (byte) 0xFF:
          logger.debug("No data received");
          break;
        default:
          throw new IllegalStateException(
              "Unexpected command status: " + HexUtil.toHex(samResponse[0]));
      }
    }
    if (samResponse[0] == (byte) 0xFF) {
      throw new CardIOException("No response from the card after RESET");
    }
    if ((samResponse[0] & (byte) 0xFC) == (byte) 0x80) {
      // send PPS in ISO mode
      firmwareCommandSender.send(
          new FirmwareCommand(SET_SAM_BAUDRATE_PPS, new byte[] {0, (byte) 0x96}));
    }
    int atrLength = samResponse.length - 2;
    byte[] atr = new byte[atrLength];
    System.arraycopy(samResponse, 2, atr, 0, atrLength);
    powerOnData = HexUtil.toHex(atr);
  }

  @Override
  public void closePhysicalChannel() throws ReaderIOException {
    powerOnData = null;
  }

  @Override
  public boolean isPhysicalChannelOpen() {
    return powerOnData != null;
  }

  @Override
  public boolean checkCardPresence() {
    return true;
  }

  @Override
  public String getPowerOnData() {
    return powerOnData;
  }

  @Override
  public byte[] transmitApdu(byte[] apduIn) throws ReaderIOException, CardIOException {
    byte direction = determineDirection(apduIn);
    byte[] samResponse =
        firmwareCommandSender.send(new FirmwareCommand(SEND_TO_SAM, apduIn, slotNumber, direction));

    if (samResponse[0] == 0) {
      // Option: Return a wrapped response to avoid array copying, or change method's contract if
      // possible
      return Arrays.copyOfRange(samResponse, 2, samResponse.length); // If array copy is unavoidable
    }
    throw new CardIOException("Unexpected command status: " + HexUtil.toHex(samResponse[0]));
  }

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

  @Override
  public boolean isContactless() {
    return false;
  }

  @Override
  public void onUnregister() {
    /* Nothing to do here in this reader */
  }
}
