/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

import static com.sncf.keyple.plugin.paragonid.gen5xx.FirmwareCscCommandId.SOFTWARE_VERSION;

import java.util.concurrent.atomic.AtomicBoolean;
import javax.smartcardio.*;
import org.eclipse.keyple.core.plugin.CardIOException;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.plugin.TaskCanceledException;
import org.eclipse.keyple.core.plugin.spi.reader.observable.ObservableReaderSpi;
import org.eclipse.keyple.core.plugin.spi.reader.observable.state.insertion.CardInsertionWaiterBlockingSpi;
import org.eclipse.keyple.core.plugin.spi.reader.observable.state.removal.CardRemovalWaiterBlockingSpi;
import org.eclipse.keyple.core.util.Assert;
import org.eclipse.keyple.core.util.HexUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxContactlessReaderAdapter
    implements ParagonIDGen5xxContactlessReader,
        ObservableReaderSpi,
        CardInsertionWaiterBlockingSpi,
        CardRemovalWaiterBlockingSpi {
  private static final Logger logger =
      LoggerFactory.getLogger(ParagonIDGen5xxContactlessReaderAdapter.class);
  private static final int SCARD_CTL_CODE_WINDOWS = 0x00310000 | (3500 << 2);
  private static final int SCARD_CTL_CODE_OTHERS = 0x42000000 | 1;
  private static final int SCARD_CTL_CODE;

  static {
    if (System.getProperty("os.name").toLowerCase().contains("win")) {
      SCARD_CTL_CODE = SCARD_CTL_CODE_WINDOWS;
    } else {
      SCARD_CTL_CODE = SCARD_CTL_CODE_OTHERS;
    }
  }

  private static final int CCID_SERIAL_NUMBER_LENGTH = 8;
  private static final int CCID_SERIAL_NUMBER_EEPROM_OFFSET = 0x23;
  private final CardTerminal terminal;

  private final FirmwareCommandSender firmwareCommandSender;
  private Card card;
  private CardChannel channel;
  private String protocol = IsoProtocol.ANY.getValue();
  private boolean isModeExclusive = false;
  private DisconnectionMode disconnectionMode = DisconnectionMode.RESET;

  // the latency delay value (in ms) determines the maximum time during which the
  // waitForCardPresent blocking functions will execute.
  // This will correspond to the capacity to react to the interrupt signal of
  // the thread.
  private static final long INSERTION_LATENCY = 500;
  private final AtomicBoolean loopWaitCard = new AtomicBoolean();

  // the latency delay value (in ms) determines the maximum time during which the
  // waitForCardAbsent blocking functions will execute.
  // This will correspond to the capacity to react to the interrupt signal of
  // the thread (see cancel method of the Future object)
  private static final long REMOVAL_LATENCY = 500;
  private final AtomicBoolean loopWaitCardRemoval = new AtomicBoolean();
  private final String name;

  ParagonIDGen5xxContactlessReaderAdapter(CardTerminal terminal) {
    this.terminal = terminal;
    name = terminal.getName();
    firmwareCommandSender = new FirmwareCommandSender(this);
  }

  FirmwareCommandSender getFirmwareCommandSender() {
    return firmwareCommandSender;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void onStartDetection() {}

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void onStopDetection() {}

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getName() {
    return name;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void openPhysicalChannel() throws ReaderIOException, CardIOException {

    /* init of the card physical channel: if not yet established, opening of a new physical channel */
    try {
      if (card == null) {
        logger.debug(
            "{}: opening of a card physical channel for protocol '{}'", this.getName(), protocol);
        this.card = this.terminal.connect(protocol);
        if (isModeExclusive) {
          card.beginExclusive();
          logger.debug("{}: opening of a card physical channel in exclusive mode.", this.getName());
        } else {
          logger.debug("{}: opening of a card physical channel in shared mode.", this.getName());
        }
      }
      this.channel = card.getBasicChannel();
    } catch (CardException e) {
      throw new ReaderIOException(getName() + ": Error while opening Physical Channel", e);
    }
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void closePhysicalChannel() throws ReaderIOException {
    try {
      if (card != null) {
        channel = null;
        card.disconnect(disconnectionMode == DisconnectionMode.RESET);
        card = null;
      } else {
        logger.debug(
            "{}: card object found null when closing the physical channel.", this.getName());
      }
    } catch (CardException e) {
      throw new ReaderIOException("Error while closing physical channel", e);
    }
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public boolean isPhysicalChannelOpen() {
    return card != null;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public boolean checkCardPresence() throws ReaderIOException {
    try {
      return terminal.isCardPresent();
    } catch (CardException e) {
      throw new ReaderIOException("Exception occurred in isCardPresent", e);
    }
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getPowerOnData() {
    return HexUtil.toHex(card.getATR().getBytes());
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public byte[] transmitApdu(byte[] apduCommandData) throws ReaderIOException, CardIOException {
    byte[] apduResponseData;
    if (channel != null) {
      try {
        apduResponseData = channel.transmit(new CommandAPDU(apduCommandData)).getBytes();
      } catch (CardException e) {
        if (e.getMessage().contains("REMOVED")) {
          throw new CardIOException(this.getName() + ":" + e.getMessage(), e);
        } else {
          throw new ReaderIOException(this.getName() + ":" + e.getMessage(), e);
        }
      } catch (IllegalStateException e) {
        // card could have been removed prematurely
        throw new CardIOException(this.getName() + ":" + e.getMessage(), e);
      } catch (IllegalArgumentException e) {
        // scardtransmit returned an empty array
        throw new CardIOException(this.getName() + ":" + e.getMessage(), e);
      }
    } else {
      // could occur if the card was removed
      throw new CardIOException(this.getName() + ": null channel.");
    }
    return apduResponseData;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public boolean isContactless() {
    return true;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void onUnregister() {}

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void waitForCardInsertion() throws ReaderIOException, TaskCanceledException {
    if (logger.isTraceEnabled()) {
      logger.trace(
          "{}: start waiting for the insertion of a card in a loop with a latency of {} ms.",
          this.getName(),
          INSERTION_LATENCY);
    }

    // activate loop
    loopWaitCard.set(true);

    try {
      while (loopWaitCard.get()) {
        if (terminal.waitForCardPresent(INSERTION_LATENCY)) {
          // card inserted
          if (logger.isTraceEnabled()) {
            logger.trace("{}: card inserted.", this.getName());
          }
          return;
        }
        if (Thread.interrupted()) {
          break;
        }
      }
    } catch (CardException e) {
      // here, it is a communication failure with the reader
      throw new ReaderIOException(
          this.getName() + ": an error occurred while waiting for a card insertion.", e);
    }
    throw new TaskCanceledException(
        this.getName() + ": the wait for a card insertion task has been cancelled.");
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void stopWaitForCardInsertion() {
    if (logger.isTraceEnabled()) {
      logger.trace("{}: stop waiting for card insertion requested.", this.getName());
    }
    loopWaitCard.set(false);
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void waitForCardRemoval() throws ReaderIOException, TaskCanceledException {
    if (logger.isTraceEnabled()) {
      logger.trace(
          "{}: start waiting for the removal of the card in a loop with a latency of {} ms.",
          this.getName(),
          REMOVAL_LATENCY);
    }

    // activate loop
    loopWaitCardRemoval.set(true);

    try {
      while (loopWaitCardRemoval.get()) {
        if (terminal.waitForCardAbsent(REMOVAL_LATENCY)) {
          // card removed
          if (logger.isTraceEnabled()) {
            logger.trace("{}: card removed.", this.getName());
          }
          return;
        }
        if (Thread.interrupted()) {
          break;
        }
      }
    } catch (CardException e) {
      // here, it is a communication failure with the reader
      throw new ReaderIOException(
          this.getName() + ": an error occurred while waiting for the card removal.", e);
    }
    throw new TaskCanceledException(
        this.getName() + ": the wait for the card removal task has been cancelled.");
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void stopWaitForCardRemoval() {
    if (logger.isTraceEnabled()) {
      logger.trace("{}: stop waiting for the card removal requested.", this.getName());
    }
    loopWaitCardRemoval.set(false);
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public ParagonIDGen5xxContactlessReader setSharingMode(SharingMode sharingMode) {
    Assert.getInstance().notNull(sharingMode, "sharingMode");
    if (logger.isTraceEnabled()) {
      logger.trace("{}: set sharing mode to {}", getName(), sharingMode.name());
    }
    if (sharingMode == SharingMode.SHARED) {
      // if a card is present, change the mode immediately
      if (card != null) {
        try {
          card.endExclusive();
        } catch (CardException e) {
          throw new IllegalStateException("Couldn't disable exclusive mode", e);
        }
      }
      isModeExclusive = false;
    } else if (sharingMode == SharingMode.EXCLUSIVE) {
      isModeExclusive = true;
    }
    return this;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public ParagonIDGen5xxContactlessReader setIsoProtocol(IsoProtocol isoProtocol) {
    Assert.getInstance().notNull(isoProtocol, "isoProtocol");
    if (logger.isTraceEnabled()) {
      logger.trace(
          "{}: set ISO protocol to {} ({})", getName(), isoProtocol.name(), isoProtocol.getValue());
    }
    protocol = isoProtocol.getValue();
    return this;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public ParagonIDGen5xxContactlessReader setDisconnectionMode(
      DisconnectionMode disconnectionMode) {
    Assert.getInstance().notNull(disconnectionMode, "disconnectionMode");
    if (logger.isTraceEnabled()) {
      logger.trace("{}: set disconnection to {}", getName(), disconnectionMode.name());
    }
    this.disconnectionMode = disconnectionMode;
    return this;
  }

  @Override
  public String readFirmwareVersion() {
    byte[] firmwareVersionBytes;
    try {
      firmwareVersionBytes = firmwareCommandSender.send(new FirmwareCommand(SOFTWARE_VERSION));
    } catch (ReaderIOException e) {
      return null;
    }
    if (firmwareVersionBytes != null) {
      return new String(firmwareVersionBytes);
    } else {
      return null;
    }
  }

  @Override
  public byte[] readSerialNumber() throws ReaderIOException {
    byte[] serialNumber = new byte[CCID_SERIAL_NUMBER_LENGTH];
    for (int i = 0; i < CCID_SERIAL_NUMBER_LENGTH; i++) {
      byte[] firmwareResponse =
          firmwareCommandSender.send(
              new FirmwareCommand(
                  FirmwareCscCommandId.READ_CONFIG_EEPROM,
                  new byte[] {(byte) (CCID_SERIAL_NUMBER_EEPROM_OFFSET + i)}));
      serialNumber[i] = firmwareResponse[1];
    }
    return serialNumber;
  }

  @Override
  public void writeSerialNumber(byte[] serialNumber) throws ReaderIOException {
    Assert.getInstance()
        .notNull(serialNumber, "serialNumber")
        .isEqual(serialNumber.length, 8, "serialNumber");

    for (int i = 0; i < CCID_SERIAL_NUMBER_LENGTH; i++) {
      byte[] firmwareResponse =
          firmwareCommandSender.send(
              new FirmwareCommand(
                  FirmwareCscCommandId.WRITE_CONFIG_EEPROM,
                  new byte[] {(byte) (CCID_SERIAL_NUMBER_EEPROM_OFFSET + i), serialNumber[i]}));
      if (firmwareResponse[0] != 1) {
        throw new ReaderIOException(
            "Invalid execution status while writing serial number: "
                + HexUtil.toHex(firmwareResponse[0]));
      }
    }
  }

  /**
   * Transmit a control command
   *
   * @param command The command payload.
   * @return the response from the reader
   * @throws ReaderIOException If the communication with the reader failed.
   */
  byte[] transmitControlCommand(byte[] command) throws ReaderIOException {
    Assert.getInstance().notNull(command, "command");
    byte[] response;
    try {
      if (card != null) {
        response = card.transmitControlCommand(SCARD_CTL_CODE, command);
      } else {
        Card virtualCard = terminal.connect("DIRECT");
        response = virtualCard.transmitControlCommand(SCARD_CTL_CODE, command);
        virtualCard.disconnect(false);
      }
    } catch (CardException e) {
      throw new ReaderIOException("Reader failure.", e);
    }
    return response;
  }
}
