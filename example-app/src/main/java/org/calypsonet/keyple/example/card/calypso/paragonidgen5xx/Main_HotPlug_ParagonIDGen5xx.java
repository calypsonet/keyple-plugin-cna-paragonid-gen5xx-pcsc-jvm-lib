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
package org.calypsonet.keyple.example.card.calypso.paragonidgen5xx;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.calypsonet.keyple.plugin.paragonid.gen5xx.ParagonIDGen5xxDevice;
import org.calypsonet.keyple.plugin.paragonid.gen5xx.ParagonIDGen5xxPlugin;
import org.calypsonet.keyple.plugin.paragonid.gen5xx.ParagonIDGen5xxPluginFactoryProvider;
import org.eclipse.keyple.core.service.ObservablePlugin;
import org.eclipse.keyple.core.service.Plugin;
import org.eclipse.keyple.core.service.SmartCardService;
import org.eclipse.keyple.core.service.SmartCardServiceProvider;
import org.eclipse.keyple.plugin.pcsc.PcscPluginFactoryBuilder;
import org.eclipse.keyple.plugin.pcsc.PcscReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Demonstrates hot-plug support for Paragon ID Gen5xx readers.
 *
 * <p>The standard PC/SC plugin is used in observable mode. Each time a reader is connected or
 * disconnected, the Paragon ID plugin is refreshed via {@link ParagonIDGen5xxPlugin#refresh}:
 *
 * <ul>
 *   <li>SAM readers of a newly connected Gen5xx device are added to the plugin.
 *   <li>SAM readers of a disconnected Gen5xx device are removed from the plugin.
 *   <li>SAM readers of devices that remain connected are preserved unchanged.
 * </ul>
 *
 * <p>Press ENTER to stop the application.
 */
public class Main_HotPlug_ParagonIDGen5xx {

  private static final Logger logger = LoggerFactory.getLogger(Main_HotPlug_ParagonIDGen5xx.class);

  public static void main(String[] args) {
    logger.info("= Paragon ID Gen5xx hot-plug demo ========================================");

    SmartCardService smartCardService = SmartCardServiceProvider.getService();

    // -------------------------------------------------------------------------
    // Step 1 – Register the PC/SC plugin
    //
    // The PC/SC plugin is observable by nature: it monitors reader connections
    // and disconnections in a background thread.
    // -------------------------------------------------------------------------

    ObservablePlugin pcscPlugin =
        (ObservablePlugin)
            smartCardService.registerPlugin(PcscPluginFactoryBuilder.builder().build());

    // -------------------------------------------------------------------------
    // Step 2 – Register the Paragon ID plugin with the readers currently present
    //
    // The plugin scans this initial list once to create the corresponding SAM
    // readers. Subsequent hot-plug events are handled by refresh().
    // -------------------------------------------------------------------------

    Plugin paragonIdPlugin =
        smartCardService.registerPlugin(
            ParagonIDGen5xxPluginFactoryProvider.provideFactory(collectPcscReaders(pcscPlugin)));

    ParagonIDGen5xxPlugin paragonIdPluginExt =
        paragonIdPlugin.getExtension(ParagonIDGen5xxPlugin.class);

    logDeviceState(paragonIdPluginExt);

    // -------------------------------------------------------------------------
    // Step 3 – Observe the PC/SC plugin for reader connection/disconnection
    //
    // The exception handler is mandatory before adding the first observer.
    // -------------------------------------------------------------------------

    pcscPlugin.setPluginObservationExceptionHandler(
        (pluginName, e) ->
            logger.error(
                "Plugin observation error on {}: {}", pluginName, e.getMessage(), e));

    pcscPlugin.addObserver(
        event -> {
          logger.info(
              "PC/SC event: {} – affected reader(s): {}",
              event.getType(),
              event.getReaderNames());

          // Collect the current snapshot of PC/SC readers (already updated by
          // the PC/SC plugin before this callback is invoked) and refresh the
          // Paragon ID plugin. The refresh performs a differential update:
          //   - removed readers -> their 4 SAM readers are unregistered
          //   - new readers     -> their 4 SAM readers are registered
          //   - unchanged       -> their SAM readers are preserved
          paragonIdPluginExt.refresh(collectPcscReaders(pcscPlugin));

          logDeviceState(paragonIdPluginExt);
        });

    logger.info("Hot-plug observation started. Connect or disconnect Gen5xx readers.");
    logger.info("Press ENTER to stop.");
    try {
      System.in.read();
    } catch (IOException e) {
      logger.warn("Failed to read from stdin: {}", e.getMessage());
    }

    // -------------------------------------------------------------------------
    // Cleanup – stop observation and unregister plugins
    // -------------------------------------------------------------------------

    pcscPlugin.clearObservers();
    smartCardService.unregisterPlugin(paragonIdPlugin.getName());
    smartCardService.unregisterPlugin(pcscPlugin.getName());
    logger.info("Application stopped.");
  }

  /**
   * Returns the current list of {@link PcscReader} instances from the given PC/SC plugin.
   *
   * <p>This snapshot is built after each plugin event, so it always reflects the actual hardware
   * state at the time of the call.
   */
  private static List<PcscReader> collectPcscReaders(Plugin pcscPlugin) {
    List<PcscReader> readers = new ArrayList<>();
    for (String name : pcscPlugin.getReaderNames()) {
      readers.add(pcscPlugin.getReaderExtension(PcscReader.class, name));
    }
    return readers;
  }

  /** Logs the current set of connected Gen5xx devices and their SAM slot names. */
  private static void logDeviceState(ParagonIDGen5xxPlugin paragonIdPlugin) {
    Map<String, ParagonIDGen5xxDevice> devices = paragonIdPlugin.getDevices();
    if (devices.isEmpty()) {
      logger.info("No Gen5xx device connected.");
    } else {
      logger.info("{} Gen5xx device(s) connected:", devices.size());
      for (String terminalName : devices.keySet()) {
        logger.info(
            "  -> {} -> SAM SLOT 0..3", terminalName);
      }
    }
  }
}
