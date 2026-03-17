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

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.eclipse.keyple.core.plugin.PluginIOException;
import org.eclipse.keyple.core.plugin.spi.PluginSpi;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxPluginAdapter implements ParagonIDGen5xxPlugin, PluginSpi {
  private static final Logger logger = LoggerFactory.getLogger(ParagonIDGen5xxPluginAdapter.class);
  private static final String PARAGON_ID_GEN_5_XX_READER_IDENTIFIER = "GEN5XX";
  private final Collection<PcscReader> pcscReaders;
  private final Set<ReaderSpi> readerSpis = new HashSet<>();
  private final Map<String, ParagonIDGen5xxDeviceAdapter> devices = new HashMap<>();

  ParagonIDGen5xxPluginAdapter(Collection<PcscReader> pcscReaders) {
    this.pcscReaders = pcscReaders;
  }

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
    for (PcscReader pcscReader : pcscReaders) {
      processReader(pcscReader);
    }
    return readerSpis;
  }

  private void processReader(PcscReader pcscReader) {
    String readerName = ((ReaderSpi) pcscReader).getName();
    ParagonIDGen5xxDeviceAdapter deviceAdapter = new ParagonIDGen5xxDeviceAdapter(pcscReader);
    String firmwareVersion;
    try {
      firmwareVersion = deviceAdapter.readFirmwareVersion();
    } catch (IOException e) {
      // not a compliant reader
      if (logger.isDebugEnabled()) {
        logger.debug("Reader '{}' is not a compliant reader: {}", readerName, e.getMessage(), e);
      }
      return;
    }
    if (!firmwareVersion.toUpperCase().contains(PARAGON_ID_GEN_5_XX_READER_IDENTIFIER)) {
      // bad reader type
      logger.error("Bad reader version string: {}", firmwareVersion);
      return;
    }
    logger.info("Firmware version: {}", firmwareVersion);
    devices.put(deviceAdapter.getName(), deviceAdapter);
    for (byte i = 1; i <= 4; i++) {
      readerSpis.add(
          new ParagonIDGen5xxContactReaderAdapter(
              i, deviceAdapter.getName(), deviceAdapter.getFirmwareCommandSender()));
    }
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public Map<String, ParagonIDGen5xxDevice> getDevices() {
    return Collections.unmodifiableMap(devices);
  }

  /**
   * {@inheritDoc}
   *
   * @since 1.0.0
   */
  @Override
  public void onUnregister() {
    // NO OPERATION
  }
}
