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

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.keyple.core.plugin.AutonomousObservablePluginApi;
import org.eclipse.keyple.core.plugin.spi.AutonomousObservablePluginSpi;
import org.eclipse.keyple.core.plugin.spi.reader.ReaderSpi;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ParagonIDGen5xxPluginAdapter implements ParagonIDGen5xxPlugin, AutonomousObservablePluginSpi {

  private static final Logger logger = LoggerFactory.getLogger(ParagonIDGen5xxPluginAdapter.class);
  private static final String PARAGON_ID_GEN_5_XX_READER_IDENTIFIER = "GEN5XX";

  private final Collection<PcscReader> initialPcscReaders;

  /** SAM readers grouped by terminal name: one entry per Gen5xx device, with 4 SAM readers each. */
  private final Map<String, Set<ReaderSpi>> samReaderSpis = new HashMap<>();

  private final Map<String, ParagonIDGen5xxDeviceAdapter> devices = new HashMap<>();
  private AutonomousObservablePluginApi autonomousObservablePluginApi;

  ParagonIDGen5xxPluginAdapter(Collection<PcscReader> pcscReaders) {
    this.initialPcscReaders = pcscReaders;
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
   * @since 2.0.0
   * @deprecated Use {@link #setCallback(AutonomousObservablePluginApi)} instead.
   */
  @Deprecated
  @Override
  public void connect(AutonomousObservablePluginApi autonomousObservablePluginApi) {
    setCallback(autonomousObservablePluginApi);
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void setCallback(AutonomousObservablePluginApi callback) {
    this.autonomousObservablePluginApi = callback;
  }

  /**
   * {@inheritDoc}
   *
   * <p>Called once by Keyple during plugin registration to discover the initial set of SAM readers.
   *
   * @since 1.0.0
   */
  @Override
  public Set<ReaderSpi> searchAvailableReaders() {
    Set<ReaderSpi> allReaders = new HashSet<>();
    for (PcscReader pcscReader : initialPcscReaders) {
      Set<ReaderSpi> spis = processReader(pcscReader);
      if (spis != null) {
        allReaders.addAll(spis);
      }
    }
    return allReaders;
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void refresh(Collection<PcscReader> pcscReaders) {
    // Index the new reader list by terminal name for O(1) lookup.
    Map<String, PcscReader> newReadersByName = new HashMap<>();
    for (PcscReader r : pcscReaders) {
      newReadersByName.put(((ReaderSpi) r).getName(), r);
    }

    // Terminals present before but absent now -> their SAM readers must be removed.
    Set<String> removedTerminals = new HashSet<>(devices.keySet());
    removedTerminals.removeAll(newReadersByName.keySet());

    // Terminals absent before but present now -> their SAM readers must be added.
    Set<String> addedTerminalNames = new HashSet<>(newReadersByName.keySet());
    addedTerminalNames.removeAll(devices.keySet());

    // Terminals present both before and now -> nothing to do, their SAM readers are preserved.

    // Remove SAM readers for disconnected devices.
    if (!removedTerminals.isEmpty()) {
      Set<String> samNamesToRemove = new HashSet<>();
      for (String terminal : removedTerminals) {
        Set<ReaderSpi> spis = samReaderSpis.remove(terminal);
        if (spis != null) {
          for (ReaderSpi spi : spis) {
            samNamesToRemove.add(spi.getName());
          }
        }
        devices.remove(terminal);
      }
      if (!samNamesToRemove.isEmpty()) {
        logger.info(
            "Removing SAM readers for disconnected devices [samReaderNames={}]", samNamesToRemove);
        autonomousObservablePluginApi.onReaderDisconnected(samNamesToRemove);
      }
    }

    // Add SAM readers for newly connected devices.
    if (!addedTerminalNames.isEmpty()) {
      Set<ReaderSpi> newSamReaders = new HashSet<>();
      for (String terminalName : addedTerminalNames) {
        Set<ReaderSpi> spis = processReader(newReadersByName.get(terminalName));
        if (spis != null) {
          newSamReaders.addAll(spis);
        }
      }
      if (!newSamReaders.isEmpty()) {
        logger.info(
            "Adding SAM readers for newly connected devices [samReaderNames={}]",
            newSamReaders.stream().map(ReaderSpi::getName).collect(Collectors.toList()));
        autonomousObservablePluginApi.onReaderConnected(newSamReaders);
      }
    }
  }

  /**
   * Processes a single PC/SC reader: validates it as a Gen5xx device and, if valid, creates and
   * registers its 4 SAM readers.
   *
   * @param pcscReader The PC/SC reader to process.
   * @return The set of 4 SAM {@link ReaderSpi} instances, or {@code null} if the reader is not a
   *     compliant Gen5xx device.
   */
  private Set<ReaderSpi> processReader(PcscReader pcscReader) {
    String readerName = ((ReaderSpi) pcscReader).getName();
    ParagonIDGen5xxDeviceAdapter deviceAdapter = new ParagonIDGen5xxDeviceAdapter(pcscReader);
    String firmwareVersion;
    try {
      firmwareVersion = deviceAdapter.readFirmwareVersion();
    } catch (IOException e) {
      if (logger.isDebugEnabled()) {
        logger.debug(
            "Failed to read device firmware version. Skip non compliant device [reader={}, reason={}]",
            readerName,
            e.getMessage());
      }
      return null;
    }
    if (!firmwareVersion.toUpperCase().contains(PARAGON_ID_GEN_5_XX_READER_IDENTIFIER)) {
      logger.error(
          "Device firmware version does not match the expected version. Skip non compliant device [reader={}, readerFirmwareVersion={}, expectedFirmwareVersionRegex={}]",
          readerName,
          firmwareVersion,
          PARAGON_ID_GEN_5_XX_READER_IDENTIFIER);
      return null;
    }
    logger.info(
        "Compliant device found [reader={}, firmwareVersion={}]", readerName, firmwareVersion);
    devices.put(deviceAdapter.getName(), deviceAdapter);
    Set<ReaderSpi> spis = new HashSet<>();
    for (byte i = 1; i <= 4; i++) {
      spis.add(
          new ParagonIDGen5xxSamReaderAdapter(
              i, deviceAdapter.getName(), deviceAdapter.getFirmwareCommandSender()));
    }
    samReaderSpis.put(deviceAdapter.getName(), spis);
    return spis;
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
