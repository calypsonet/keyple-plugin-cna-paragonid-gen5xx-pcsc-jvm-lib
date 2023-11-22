/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

import java.util.HashSet;
import java.util.Set;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.CardTerminals;
import javax.smartcardio.TerminalFactory;
import org.eclipse.keyple.core.plugin.PluginIOException;
import org.eclipse.keyple.core.plugin.ReaderIOException;
import org.eclipse.keyple.core.plugin.spi.PluginSpi;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.core.util.HexUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxPluginAdapter implements ParagonIDGen5xxPlugin, PluginSpi {
  private static final Logger logger = LoggerFactory.getLogger(ParagonIDGen5xxPluginAdapter.class);
  private final Set<ReaderSpi> readerSpis = new HashSet<ReaderSpi>(5);

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public String getName() {
    return ParagonIDGen5xxConstants.PLUGIN_NAME;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public Set<ReaderSpi> searchAvailableReaders() throws PluginIOException {

    CardTerminals terminals = TerminalFactory.getDefault().terminals();
    try {
      for (CardTerminal terminal : terminals.list()) {
        if (terminal.getName().toUpperCase().contains("ASK")) {
          // terminal.
          ParagonIDGen5xxContactlessReaderAdapter contactlessReader =
              new ParagonIDGen5xxContactlessReaderAdapter(terminal);
//          contactlessReader.writeSerialNumber(HexUtil.toByteArray("FFFFFFFFFFFFFFFF"));
//          String firmwareVersion = contactlessReader.readFirmwareVersion();
//          if (firmwareVersion == null) {
//            continue;
//          }
//          logger.info("Firmware version: {}", firmwareVersion);
//          contactlessReader.writeSerialNumber(HexUtil.toByteArray("FFFFFFFFFFFFFFFF"));
//          byte[] serialNumber = contactlessReader.readSerialNumber();
//          logger.info("Serial number: {}", HexUtil.toHex(serialNumber));
          readerSpis.add(contactlessReader);
          for (byte i = 1; i <= 4; i++) {
            readerSpis.add(
                new ParagonIDGen5xxContactReaderAdapter(
                    i, contactlessReader.getName(), contactlessReader.getFirmwareCommandSender()));
          }
        }
      }
    } catch (CardException e) {
      throw new PluginIOException("Error while getting the available readers", e);
    } /*catch (ReaderIOException e) {
      throw new PluginIOException("Error while reading the reader's serial number", e);
    }*/
    return readerSpis;
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void onUnregister() {}
}
