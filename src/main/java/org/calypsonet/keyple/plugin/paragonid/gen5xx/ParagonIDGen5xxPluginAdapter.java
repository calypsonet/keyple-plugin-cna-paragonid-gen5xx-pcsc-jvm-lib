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
  private final Map<String, Set<ReaderSpi>> samReaders = new HashMap<>();
  private final Map<String, ParagonIDGen5xxDevice> devices = new HashMap<>();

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
    for (PcscReader pcscReader : initialPcscReaders) {
      processPcscReader(pcscReader);
    }
    return samReaders.values().stream().flatMap(Set::stream).collect(Collectors.toSet());
  }

  /**
   * {@inheritDoc}
   *
   * @since 2.0.0
   */
  @Override
  public void refresh(Collection<PcscReader> pcscReaders) {

    // Index the new reader list by terminal name for O(1) lookup.
    Map<String, PcscReader> pcscReadersByName = new HashMap<>();
    for (PcscReader r : pcscReaders) {
      pcscReadersByName.put(((ReaderSpi) r).getName(), r);
    }

    // Devices present before but absent now -> their SAM readers must be removed.
    Set<String> devicesToBeRemoved = new HashSet<>(devices.keySet());
    devicesToBeRemoved.removeAll(pcscReadersByName.keySet());

    // Devices absent before but present now -> their SAM readers must be added.
    Set<String> devicesToBeAdded = new HashSet<>(pcscReadersByName.keySet());
    devicesToBeAdded.removeAll(devices.keySet());

    // Devices present both before and now -> nothing to do, their SAM readers are preserved.

    // Remove SAM readers for disconnected devices.
    if (!devicesToBeRemoved.isEmpty()) {
      Set<String> samReaderNamesToBeRemoved = new HashSet<>();
      for (String deviceName : devicesToBeRemoved) {
        Set<ReaderSpi> samReadersToBeRemoved = samReaders.remove(deviceName);
        if (samReadersToBeRemoved != null) {
          for (ReaderSpi samReader : samReadersToBeRemoved) {
            samReaderNamesToBeRemoved.add(samReader.getName());
          }
        }
        devices.remove(deviceName);
      }
      if (!samReaderNamesToBeRemoved.isEmpty()) {
        logger.info(
            "Removing SAM readers for disconnected devices [samReaderNames={}]",
            samReaderNamesToBeRemoved);
        autonomousObservablePluginApi.onReaderDisconnected(samReaderNamesToBeRemoved);
      }
    }

    // Add SAM readers for newly connected devices.
    if (!devicesToBeAdded.isEmpty()) {
      Set<ReaderSpi> samReadersToBeAdded = new HashSet<>();
      for (String deviceName : devicesToBeAdded) {
        Set<ReaderSpi> deviceSamReaders = processPcscReader(pcscReadersByName.get(deviceName));
        if (deviceSamReaders != null) {
          samReadersToBeAdded.addAll(deviceSamReaders);
        }
      }
      if (!samReadersToBeAdded.isEmpty()) {
        logger.info(
            "Adding SAM readers for newly connected devices [samReaderNames={}]",
            samReadersToBeAdded.stream().map(ReaderSpi::getName).collect(Collectors.toList()));
        autonomousObservablePluginApi.onReaderConnected(samReadersToBeAdded);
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
  private Set<ReaderSpi> processPcscReader(PcscReader pcscReader) {

    String readerName = ((ReaderSpi) pcscReader).getName();

    // Init device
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
    devices.put(deviceAdapter.getName(), deviceAdapter);
    logger.info(
        "Compliant device added [reader={}, firmwareVersion={}]", readerName, firmwareVersion);

    // Update SAM readers for this device
    Set<ReaderSpi> readers = new HashSet<>();
    for (byte i = 1; i <= 4; i++) {
      readers.add(
          new ParagonIDGen5xxSamReaderAdapter(
              i, deviceAdapter.getName(), deviceAdapter.getFirmwareCommandSender()));
    }
    samReaders.put(deviceAdapter.getName(), readers);

    return readers;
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
