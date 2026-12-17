package ballistix.common.blast.tier3;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import ballistix.api.blast.IBlast;
import ballistix.api.blast.IHasCustomRender;
import ballistix.common.blast.util.Blast;
import ballistix.common.blast.util.thread.ThreadSimpleBlast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.settings.BallistixConfig;
import ballistix.registers.BallistixSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.electricity.ICapabilityElectrodynamic;
import voltaic.api.item.IItemElectric;
import voltaic.registers.VoltaicCapabilities;

public class BlastEMP extends Blast implements IHasCustomRender {

    public BlastEMP(Level world, BlockPos position, @Nullable Entity owner, @Nullable Entity blastEntity) {
	super(world, position, owner, blastEntity);
    }

    @Override
    public void doPreExplode() {
	if (!world.isClientSide()) {
	    ThreadSimpleBlast thread = this.thread = new ThreadSimpleBlast(world, position,
		    (int) BallistixConfig.INSTANCE.EXPLOSIVE_EMP_RADIUS.getAsDouble(), Integer.MAX_VALUE, null,
		    getBlastType().id());
	    thread.start();
	    world.playSound(null, position, BallistixSounds.SOUND_EMPEXPLOSION.get(), SoundSource.BLOCKS, 25, 1);
	}
    }

    private @Nullable ThreadSimpleBlast thread;
    private int pertick = -1;

    @Override
    public boolean shouldRender() {
	return pertick > 0;
    }

    private Iterator<BlockPos> cachedIterator = Collections.emptyIterator();

    @Override
    public boolean doExplode(int callCount) {
	super.doExplode(callCount);
	if (world.isClientSide()) {
	    return false;
	}
	ThreadSimpleBlast thread = this.thread;
	if (thread == null) {
	    return true;
	}
	if (!thread.isComplete) {
	    return false;
	}
	hasStarted = true;
	if (pertick == -1) {
	    pertick = (int) (thread.results.size() / BallistixConfig.INSTANCE.EXPLOSIVE_EMP_DURATION.getAsDouble() + 1);
	    cachedIterator = thread.results.iterator();
	}
	int finished = pertick;
	while (cachedIterator.hasNext()) {
	    if (finished-- < 0) {
		break;
	    }
	    BlockPos p = new BlockPos(cachedIterator.next()).offset(position);

	    if (!canHarmBlock(p)) {
		continue;
	    }
	    BlockEntity entity = world.getBlockEntity(p);
	    if (entity != null) {
		for (Direction dir : Direction.values()) {

		    ICapabilityElectrodynamic electro = world.getCapability(
			    VoltaicCapabilities.CAPABILITY_ELECTRODYNAMIC_BLOCK, p, world.getBlockState(p), entity,
			    dir);

		    if (electro != null) {
			electro.setJoulesStored(0);
		    } else {
			EnergyHandler fe = world.getCapability(Capabilities.Energy.BLOCK, p,
				world.getBlockState(p), entity, dir);

			drainEnergy(fe);
		    }
		}
	    }
	}
	if (!cachedIterator.hasNext()) {
	    float doubleSize = (float) (BallistixConfig.INSTANCE.EXPLOSIVE_EMP_RADIUS.getAsDouble() * 2.0F);
	    int x0 = Mth.floor(position.getX() - (double) doubleSize - 1.0D);
	    int x1 = Mth.floor(position.getX() + (double) doubleSize + 1.0D);
	    int y0 = Mth.floor(position.getY() - (double) doubleSize - 1.0D);
	    int y1 = Mth.floor(position.getY() + (double) doubleSize + 1.0D);
	    int z0 = Mth.floor(position.getZ() - (double) doubleSize - 1.0D);
	    int z1 = Mth.floor(position.getZ() + (double) doubleSize + 1.0D);

	    List<Entity> entities = world.getEntities(null, new AABB(x0, y0, z0, x1, y1, z1));

	    for (Entity entity : entities) {

		if (!entity.isAlive() || !canHarmEntity(entity)) {
		    continue;
		}

		EnergyHandler entityFE = entity.getCapability(Capabilities.Energy.ENTITY, null);

		if (entityFE != null)
		    drainEnergy(entityFE);

		if (entity instanceof Player player) {
		    Inventory inv = player.getInventory();
		    for (int i = 0; i < inv.getContainerSize(); i++) {

			ItemStack stack = inv.getItem(i);

			if (stack.isEmpty()) {
			    continue;
			}

			EnergyHandler itemFE = ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);

			drainEnergy(itemFE);

			if (stack.getItem() instanceof IItemElectric electric) {
			    drainEnergy(electric, stack);
			}

			inv.setItem(i, stack);

		    }

		    inv.setChanged();
		}

	    }

	    return true;
	}
	return false;
    }

    private static void drainEnergy(@Nullable EnergyHandler energy) {
	if (energy == null || energy.getCapacityAsLong() <= 0) {
	    return;
	}

	for (int i = 0; i < 100; i++) {
	    int before = energy.getAmountAsInt();

	    if (before <= 0) {
		return;
	    }

	    // Commit each extraction before checking progress, as the legacy adapter did.
	    int extracted;
	    try (Transaction transaction = Transaction.openRoot()) {
		extracted = energy.extract(before, transaction);
		transaction.commit();
	    }
	    int after = energy.getAmountAsInt();

	    if (extracted <= 0 || after >= before) {
		return;
	    }
	}
    }

    private static void drainEnergy(IItemElectric electric, ItemStack stack) {
	for (int i = 0; i < 16; i++) {
	    double before = electric.getJoulesStored(stack);

	    if (before <= 0) {
		return;
	    }

	    electric.extractPower(stack, Double.MAX_VALUE, false);

	    double after = electric.getJoulesStored(stack);

	    if (after >= before) {
		return;
	    }
	}
    }
    @Override
    public void produceParticles() {
    }

    @Override
    public boolean isInstantaneous() {
	return false;
    }

    @Override
    public IBlast getBlastType() {
	return SubtypeBlast.emp;
    }

}
