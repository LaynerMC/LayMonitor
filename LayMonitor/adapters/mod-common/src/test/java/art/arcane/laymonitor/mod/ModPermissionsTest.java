package art.arcane.laymonitor.mod;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModPermissionsTest {
    @Test
    void nodesNameTheirPermissionAtom() {
        assertEquals(Optional.of("laymonitor:use"), ModPermissions.atom("laymonitor.use"));
        assertEquals(Optional.of("laymonitor:shorthands.gms"), ModPermissions.atom("laymonitor.shorthands.gms"));
    }

    @Test
    void wildcardsAndMalformedNodesNameNoAtom() {
        assertEquals(Optional.empty(), ModPermissions.atom("laymonitor.*"));
        assertEquals(Optional.empty(), ModPermissions.atom("laymonitor"));
        assertEquals(Optional.empty(), ModPermissions.atom(null));
    }

    @Test
    void nodesAreGrantedByTheirEnclosingWildcards() {
        assertEquals(List.of("laymonitor:shorthands.gms", "laymonitor:shorthands.all", "laymonitor:all"), ModPermissions.atoms("laymonitor.shorthands.gms"));
        assertEquals(List.of("laymonitor:use", "laymonitor:all"), ModPermissions.atoms("laymonitor.use"));
        assertEquals(List.of("laymonitor:shorthands.all", "laymonitor:all"), ModPermissions.atoms("laymonitor.shorthands.*"));
        assertEquals(List.of("laymonitor:all"), ModPermissions.atoms("laymonitor.*"));
        assertEquals(List.of(), ModPermissions.atoms(null));
    }

    @Test
    void singleplayerOwnerHoldsEveryNode() {
        assertTrue(ModPermissions.worldOwner(false, true));
    }

    @Test
    void otherLanPlayersAreNotWorldOwners() {
        assertFalse(ModPermissions.worldOwner(false, false));
    }

    @Test
    void dedicatedServersHaveNoWorldOwner() {
        assertFalse(ModPermissions.worldOwner(true, true));
        assertFalse(ModPermissions.worldOwner(true, false));
    }
}
