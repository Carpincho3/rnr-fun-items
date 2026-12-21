package ru.rnr.funitems;

import java.util.HashSet;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import ru.rnr.funitems.live.LiveView;

@GameTestHolder(RNRFunItems.MOD_ID)
@PrefixGameTestTemplate(false)
public class LiveViewTests {
    @GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty")
    public static void overlapping_live_areas(GameTestHelper helper) {
        var body = new ChunkTrackingView.Positioned(new ChunkPos(-5, 0), 6);
        ChunkTrackingView previous = body;
        var loaded = new HashSet<ChunkPos>();
        body.forEach(loaded::add);
        for (int step = 0; step < 80; step++) {
            var nextBody = new ChunkTrackingView.Positioned(new ChunkPos(-5 + step / 7, 0), step < 40 ? 6 : 4);
            var camera = new ChunkTrackingView.Positioned(new ChunkPos(step - 35, step % 5), step % 7 + 2);
            ChunkTrackingView next = step % 12 == 11 ? nextBody : new LiveView(nextBody, camera);
            boolean[] changed = {false};
            LiveView.update(previous, next, pos -> {
                helper.assertTrue(!changed[0] && loaded.remove(pos), "No late or duplicate unload");
            }, () -> changed[0] = true, pos -> {
                helper.assertTrue(changed[0] && loaded.add(pos), "No early or duplicate send");
            });
            var expected = new HashSet<ChunkPos>();
            next.forEach(expected::add);
            helper.assertTrue(loaded.equals(expected), "Overlap, distance and movement keep exactly the union");
            previous = next;
        }
        helper.succeed();
    }
}
