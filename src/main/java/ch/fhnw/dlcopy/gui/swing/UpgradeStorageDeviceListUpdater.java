package ch.fhnw.dlcopy.gui.swing;

import ch.fhnw.dlcopy.DLCopy;
import ch.fhnw.dlcopy.SystemSource;
import ch.fhnw.util.Partition;
import ch.fhnw.util.StorageDevice;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import org.freedesktop.dbus.exceptions.DBusException;

/**
 * updates the list of available storage devices for the upgrader
 *
 * @author Ronny Standtke <ronny.standtke@gmx.net>
 */
public class UpgradeStorageDeviceListUpdater extends StorageDeviceListUpdater {

    private static final Logger LOGGER
            = Logger.getLogger(UpgradeStorageDeviceListUpdater.class.getName());
    private final SystemSource source;
    private final List<String> dataPartitionPasswords;

    /**
     * creates a new UpgradeStorageDeviceListUpdater
     *
     * @param source the source for upgrades
     * @param swingGUI the DLCopy Swing GUI
     * @param list the list to fill
     * @param listModel the list model
     * @param showHardDisks if true, hard disks are added, otherwise ignored
     * @param dataPartitionPasswords the manually entered passwords for the
     * encrypted data partitions of the storage devices
     */
    public UpgradeStorageDeviceListUpdater(SystemSource source,
            DLCopySwingGUI swingGUI, JList<StorageDevice> list,
            DefaultListModel<StorageDevice> listModel, boolean showHardDisks,
            List<String> dataPartitionPasswords) {

        super(swingGUI, list, listModel, showHardDisks,
                false, source.getDeviceName());

        this.source = source;
        this.dataPartitionPasswords = dataPartitionPasswords;
    }

    @Override
    public void initDevices() {
        for (StorageDevice device : storageDevices) {
            try {
                // this method tries to decrypt an encrypted data partition
                // with the default password and then with the entered passwords
                // before the actual upgrade-variant analysis
                device.getSystemUpgradeVariant(
                        DLCopy.getEnlargedSystemSize(source.getSystemSize()),
                        dataPartitionPasswords);
                Partition dataPartition = device.getDataPartition();
                for (Partition partition : device.getPartitions()) {
                    try {
                        // the password-aware variant tries to decrypt a
                        // closed LUKS partition first (with the default
                        // password and then with the entered passwords)
                        // before the space calculation
                        if (partition == dataPartition
                                || partition.isPersistencePartition()) {
                            partition.getUsedSpace(dataPartitionPasswords, true);
                        } else {
                            partition.getUsedSpace(dataPartitionPasswords, false);
                        }
                    } catch (Exception ignored) {
                    }
                }
            } catch (DBusException | IOException ex) {
                LOGGER.log(Level.WARNING, "", ex);
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "", ex);
                throw ex;
            }
        }
    }

    @Override
    public void updateGUI() {
        swingGUI.upgradeStorageDeviceListChanged();
    }
}
