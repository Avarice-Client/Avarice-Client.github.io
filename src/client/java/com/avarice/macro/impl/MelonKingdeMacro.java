package com.avarice.macro.impl;

import com.avarice.config.AvariceConfig;
import com.avarice.util.DebugUtils;
import com.avarice.helpers.RotationHelper;
import com.avarice.macro.AbstractMacro;
import com.avarice.mixin.client.MinecraftClientInvoker;
import com.avarice.util.LogUtils;
import net.minecraft.block.*;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.HashSet;
import java.util.Set;

public class MelonKingdeMacro extends AbstractMacro {

    private enum State {
        STARTING,
        PREPARE,
        LEFT,
        RIGHT,
        SWITCHING_LANE,
        DROPPING,
        ALIGN
    }

    private enum LaneSwitchDirection {
        FORWARD,
        BACKWARD
    }

    private enum StrafeSide {
        LEFT,
        RIGHT
    }

    private static final float DEFAULT_FARMING_PITCH = -58.5f;
    private static final int INITIAL_ROTATION_TICKS = 12;
    private static final int MOUSEMAT_PRE_CLICK_TICKS = 4;
    private static final int MOUSEMAT_POST_CLICK_TICKS = 4;
    private static final int MOUSEMAT_POST_HOE_TICKS = 4;
    private static final int PREPARE_WALK_TICKS = 12;
    private static final int STATE_DEBOUNCE_TICKS = 4;
    private static final int ROW_END_MISS_TICKS = 3;
    private static final int LANE_SWITCH_MAX_TICKS = 48;
    private static final int ALIGN_TICKS = 1;
    private static final int REWARP_DELAY_TICKS = 12;
    private static final int REWARP_COOLDOWN_TICKS = 40;
    private static final double DROP_THRESHOLD = 1.25;

    private State currentState;
    private Direction farmingDirection;
    private LaneSwitchDirection laneSwitchDirection;
    private int strafeDirection;
    private int stateDebounce;
    private int rowEndMissTicks;
    private int laneSwitchTicks;
    private int alignTicks;
    private int startTicks;
    private int prepareTicks;
    private int farmingAttackCheckTicks;
    private int previousLaneCoord;
    private int rewarpDelayTicks;
    private int rewarpCooldownTicks;
    private int hoeSlot;
    private int mousematSlot;
    private double lastGroundY;
    private float lockedYaw;
    private float lockedPitch;
    private boolean useMousematStartup;
    private boolean attackHeldByMacro;
    private boolean mousematClicked;
    private boolean pendingRestartAfterRewarp;
    private State nextRowState;

    @Override
    protected void onStart() {
        initializeFromCurrentPosition(true);

        LogUtils.sendSuccess(
                "Farming macro started | Facing: " + farmingDirection.name()
                        + " | Mode: MelonKingde"
                        + " | Strafe: " + (strafeDirection > 0 ? "RIGHT" : "LEFT")
        );

        if (!useMousematStartup) {
            RotationHelper.rotateTo(lockedYaw, lockedPitch, INITIAL_ROTATION_TICKS, RotationHelper.Easing.EASE_IN_OUT);
        }
    }

    @Override
    protected void onTick() {
        if (mc.player == null || mc.world == null) return;

        RotationHelper.tick();

        if (handleRewarp()) {
            return;
        }

        if (currentState != State.STARTING) {
            lockView();
            mc.options.sprintKey.setPressed(true);
            setAttackPressed(true);
        } else {
            setAttackPressed(false);
        }

        if (isActiveFarmingState()) {
            farmingAttackCheckTicks++;
            ((MinecraftClientInvoker) mc).avarice$handleBlockBreaking(true);
            if (farmingAttackCheckTicks == 20) {
                forceAttackHold();
            }
        } else {
            farmingAttackCheckTicks = 0;
        }

        if (mc.player.isOnGround()) {
            lastGroundY = mc.player.getY();
        }

        if (stateDebounce > 0) {
            stateDebounce--;
        }

        switch (currentState) {
            case STARTING -> tickStarting();
            case PREPARE -> tickPrepare();
            case LEFT -> tickStrafe(StrafeSide.LEFT);
            case RIGHT -> tickStrafe(StrafeSide.RIGHT);
            case SWITCHING_LANE -> tickSwitchingLane();
            case DROPPING -> tickDropping();
            case ALIGN -> tickAlign();
        }
    }

    @Override
    protected void onStop() {
        RotationHelper.cancel();
        rewarpDelayTicks = 0;
        rewarpCooldownTicks = 0;
        startTicks = 0;
        prepareTicks = 0;
        farmingAttackCheckTicks = 0;
        attackHeldByMacro = false;
        mousematClicked = false;
        releaseAll();
        if (mc.player != null) {
            LogUtils.sendWarning("Farming macro stopped.");
        }
    }

    private void tickStarting() {
        releaseAll();

        if (useMousematStartup) {
            selectHotbarSlot(mousematSlot);
            if (!mousematClicked) {
                if (startTicks < MOUSEMAT_PRE_CLICK_TICKS) {
                    startTicks++;
                    return;
                }
                clickAttackOnce();
                mousematClicked = true;
                startTicks = 0;
                return;
            }

            if (startTicks < MOUSEMAT_POST_CLICK_TICKS) {
                startTicks++;
                return;
            }

            equipHoeIfPresent();
            if (startTicks < MOUSEMAT_POST_CLICK_TICKS + MOUSEMAT_POST_HOE_TICKS) {
                startTicks++;
                return;
            }
            changeState(State.PREPARE);
            return;
        }

        if (RotationHelper.isDone()) {
            equipHoeIfPresent();
            changeState(State.PREPARE);
        }
    }

    private void tickPrepare() {
        equipHoeIfPresent();
        setAttackPressed(true);
        mc.options.forwardKey.setPressed(true);
        mc.options.backKey.setPressed(false);
        mc.options.leftKey.setPressed(false);
        mc.options.rightKey.setPressed(false);
        prepareTicks++;
        if (prepareTicks >= PREPARE_WALK_TICKS) {
            changeState(calculateDirection());
        }
    }

    private boolean handleRewarp() {
        if (!AvariceConfig.INSTANCE.hasRewarpPoint) {
            rewarpDelayTicks = 0;
            if (rewarpCooldownTicks > 0) {
                rewarpCooldownTicks--;
            }
            return false;
        }

        BlockPos playerPos = mc.player.getBlockPos();
        BlockPos rewarpPos = AvariceConfig.INSTANCE.getRewarpBlockPos();
        boolean onRewarpBlock = playerPos.equals(rewarpPos);

        if (!onRewarpBlock) {
            rewarpDelayTicks = 0;
            if (pendingRestartAfterRewarp) {
                pendingRestartAfterRewarp = false;
                initializeFromCurrentPosition(false);
                LogUtils.sendSuccess("Rewarp complete. Reinitializing farming macro.");

                if (!useMousematStartup) {
                    RotationHelper.rotateTo(lockedYaw, lockedPitch, INITIAL_ROTATION_TICKS, RotationHelper.Easing.EASE_IN_OUT);
                }
            }

            if (rewarpCooldownTicks > 0) {
                rewarpCooldownTicks--;
            }
            return false;
        }

        releaseMovement();
        setAttackPressed(false);
        mc.options.sprintKey.setPressed(false);

        if (rewarpCooldownTicks > 0) {
            rewarpCooldownTicks--;
            return true;
        }

        rewarpDelayTicks++;
        if (rewarpDelayTicks < REWARP_DELAY_TICKS) {
            return true;
        }

        rewarpDelayTicks = 0;
        rewarpCooldownTicks = REWARP_COOLDOWN_TICKS;
        pendingRestartAfterRewarp = true;

        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendChatCommand("warp garden");
            LogUtils.sendWarning("Reached rewarp point. Sending /warp garden.");
        }

        return true;
    }

    private void initializeFromCurrentPosition(boolean fullReset) {
        CropScanResult cropScan = scanMelonPumpkinDirections();
        farmingDirection = cropScan.direction();

        if (farmingDirection == null) {
            farmingDirection = mc.player.getHorizontalFacing();
            lockedYaw = directionToYaw(farmingDirection);
            lockedPitch = DEFAULT_FARMING_PITCH;

            if (cropScan.cropTypeCount() > 1) {
                LogUtils.sendWarning("Multiple melon/pumpkin types detected. Using the direction you're looking.");
            } else if (cropScan.directionCount() > 1) {
                LogUtils.sendWarning("Multiple melon/pumpkin directions detected. Using the direction you're looking.");
            } else {
                LogUtils.sendWarning("No nearby melon/pumpkin direction found. Using the direction you're looking.");
            }
        } else {
            lockedYaw = directionToYaw(farmingDirection);
            lockedPitch = DEFAULT_FARMING_PITCH;
        }

        useMousematStartup = false;
        mousematSlot = -1;
        if (AvariceConfig.INSTANCE.useMousepad) {
            mousematSlot = findHotbarSlotContaining("Squeaky Mousemat");
            if (mousematSlot != -1) {
                useMousematStartup = true;
                lockedYaw = mc.player.getYaw();
                lockedPitch = mc.player.getPitch();
            }
        }

        hoeSlot = findHoeSlot();
        if (hoeSlot == -1) {
            LogUtils.sendWarning("No hoe found in hotbar. Continuing with the current slot.");
        }

        strafeDirection = detectInitialStrafeDirection();
        laneSwitchDirection = null;
        stateDebounce = STATE_DEBOUNCE_TICKS;
        rowEndMissTicks = 0;
        laneSwitchTicks = 0;
        alignTicks = 0;
        startTicks = 0;
        prepareTicks = 0;
        farmingAttackCheckTicks = 0;
        mousematClicked = false;
        lastGroundY = mc.player.getY();
        previousLaneCoord = getLaneTravelCoord();
        nextRowState = null;
        currentState = State.STARTING;

        if (fullReset) {
            rewarpDelayTicks = 0;
            rewarpCooldownTicks = 0;
        }
    }

    private void tickStrafe(StrafeSide localDirection) {
        equipHoeIfPresent();
        setAttackPressed(true);
        mc.options.forwardKey.setPressed(AvariceConfig.INSTANCE.holdWWhileFarming);
        mc.options.backKey.setPressed(false);

        if (localDirection == StrafeSide.LEFT) {
            mc.options.leftKey.setPressed(true);
            mc.options.rightKey.setPressed(false);
        } else {
            mc.options.rightKey.setPressed(true);
            mc.options.leftKey.setPressed(false);
        }

        if (stateDebounce > 0) {
            return;
        }

        Direction worldDirection = localDirection == StrafeSide.LEFT
                ? rotateLeft(farmingDirection)
                : rotateRight(farmingDirection);

        if (!isContinueBlocked(worldDirection)) {
            rowEndMissTicks = 0;
            return;
        }

        rowEndMissTicks++;
        if (rowEndMissTicks < ROW_END_MISS_TICKS) {
            return;
        }

        LaneSwitchDirection nextLaneDirection = chooseLaneSwitchDirection();
        if (nextLaneDirection != null) {
            laneSwitchDirection = nextLaneDirection;
            nextRowState = localDirection == StrafeSide.LEFT ? State.RIGHT : State.LEFT;
            laneSwitchTicks = 0;
            previousLaneCoord = getLaneTravelCoord();
            rowEndMissTicks = 0;
            changeState(State.SWITCHING_LANE);
            return;
        }

        State reverseState = localDirection == StrafeSide.LEFT ? State.RIGHT : State.LEFT;
        Direction reverseDirection = reverseState == State.LEFT
                ? rotateLeft(farmingDirection)
                : rotateRight(farmingDirection);

        if (isStrafeWalkable(reverseDirection)) {
            changeState(reverseState);
            return;
        }

        LogUtils.sendError("No safe lane change found and the opposite side is blocked. Macro stopped.");
        stop();
    }

    private void tickSwitchingLane() {
        if (laneSwitchDirection == null) {
            stop();
            return;
        }

        equipHoeIfPresent();
        setAttackPressed(true);
        mc.options.leftKey.setPressed(false);
        mc.options.rightKey.setPressed(false);

        if (laneSwitchDirection == LaneSwitchDirection.FORWARD) {
            mc.options.forwardKey.setPressed(true);
            mc.options.backKey.setPressed(false);
        } else {
            mc.options.forwardKey.setPressed(false);
            mc.options.backKey.setPressed(true);
        }

        laneSwitchTicks++;

        if (!mc.player.isOnGround() || Math.abs(mc.player.getY() - lastGroundY) > DROP_THRESHOLD) {
            changeState(State.DROPPING);
            return;
        }

        if (stateDebounce > 0) {
            return;
        }

        boolean movedToNextLane = Math.abs(getLaneTravelCoord() - previousLaneCoord) >= 1;
        if (movedToNextLane && isNextRowReady()) {
            changeState(nextRowState != null ? nextRowState : calculateDirection());
            return;
        }

        if (laneSwitchTicks >= LANE_SWITCH_MAX_TICKS) {
            if (movedToNextLane && hasAnyStrafeOption()) {
                changeState(calculateDirection());
                return;
            }

            LogUtils.sendError("Lane switch stalled. Macro stopped to avoid desync.");
            stop();
        }
    }

    private void tickDropping() {
        releaseMovement();
        setAttackPressed(true);

        if (!mc.player.isOnGround()) {
            return;
        }

        if (Math.abs(mc.player.getY() - lastGroundY) > DROP_THRESHOLD) {
            lastGroundY = mc.player.getY();
            laneSwitchDirection = null;
            changeState(nextRowState != null ? nextRowState : State.ALIGN);
            return;
        }

        lastGroundY = mc.player.getY();
        changeState(nextRowState != null ? nextRowState : State.ALIGN);
    }

    private void tickAlign() {
        releaseMovement();
        setAttackPressed(true);

        alignTicks++;
        if (alignTicks >= ALIGN_TICKS) {
            changeState(calculateDirection());
        }
    }

    private State calculateDirection() {
        Direction left = rotateLeft(farmingDirection);
        Direction right = rotateRight(farmingDirection);
        boolean wallLeft = hasImmediateWall(left);
        boolean wallRight = hasImmediateWall(right);

        if (wallLeft && !wallRight && isStrafeWalkable(right)) {
            return State.RIGHT;
        }

        if (wallRight && !wallLeft && isStrafeWalkable(left)) {
            return State.LEFT;
        }

        if (strafeDirection > 0 && isStrafeWalkable(right)) {
            return State.RIGHT;
        }

        if (strafeDirection < 0 && isStrafeWalkable(left)) {
            return State.LEFT;
        }

        if (isStrafeWalkable(left)) {
            return State.LEFT;
        }

        if (isStrafeWalkable(right)) {
            return State.RIGHT;
        }

        return strafeDirection > 0 ? State.RIGHT : State.LEFT;
    }

    private CropScanResult scanMelonPumpkinDirections() {
        Set<Direction> directions = new HashSet<>();
        Set<String> cropTypes = new HashSet<>();
        Direction exactDirection = null;

        Direction[] cardinals = {
                Direction.NORTH,
                Direction.SOUTH,
                Direction.EAST,
                Direction.WEST
        };

        for (int dist = 1; dist <= 4; dist++) {
            for (Direction dir : cardinals) {
                Block block = mc.world.getBlockState(cropPos(dir, dist)).getBlock();
                if (!isMelonPumpkinBlock(block)) {
                    continue;
                }

                directions.add(dir);
                cropTypes.add(block.getTranslationKey());
                if (exactDirection == null) {
                    exactDirection = dir;
                }
            }
        }

        if (directions.size() == 1 && cropTypes.size() <= 1) {
            return new CropScanResult(exactDirection, directions.size(), cropTypes.size());
        }

        return new CropScanResult(null, directions.size(), cropTypes.size());
    }

    private int detectInitialStrafeDirection() {
        Direction left = rotateLeft(farmingDirection);
        Direction right = rotateRight(farmingDirection);
        boolean wallLeft = hasImmediateWall(left);
        boolean wallRight = hasImmediateWall(right);

        if (wallLeft && !wallRight) return 1;
        if (wallRight && !wallLeft) return -1;
        if (isStrafeWalkable(right) && !isStrafeWalkable(left)) return 1;
        if (isStrafeWalkable(left) && !isStrafeWalkable(right)) return -1;
        return 1;
    }

    private LaneSwitchDirection chooseLaneSwitchDirection() {
        boolean canMoveForward = isLaneTravelOpen(farmingDirection);
        boolean canMoveBackward = isLaneTravelOpen(farmingDirection.getOpposite());

        if (canMoveForward) return LaneSwitchDirection.FORWARD;
        if (canMoveBackward) return LaneSwitchDirection.BACKWARD;
        return null;
    }

    private boolean isContinueBlocked(Direction strafeWorldDirection) {
        if (!isStrafeWalkable(strafeWorldDirection)) {
            return true;
        }

        boolean noCropOnEdge = !hasCropInDirection(strafeWorldDirection, 1)
                && !hasCropInDirection(strafeWorldDirection, 2);
        return noCropOnEdge && chooseLaneSwitchDirection() != null;
    }

    private boolean hasAnyStrafeOption() {
        return isStrafeWalkable(rotateLeft(farmingDirection))
                || isStrafeWalkable(rotateRight(farmingDirection))
                || hasCropInDirection(rotateLeft(farmingDirection), 1)
                || hasCropInDirection(rotateRight(farmingDirection), 1);
    }

    private boolean isNextRowReady() {
        if (nextRowState == State.LEFT) {
            Direction left = rotateLeft(farmingDirection);
            return isStrafeWalkable(left) || hasCropInDirection(left, 1) || hasCropInDirection(left, 2);
        }

        if (nextRowState == State.RIGHT) {
            Direction right = rotateRight(farmingDirection);
            return isStrafeWalkable(right) || hasCropInDirection(right, 1) || hasCropInDirection(right, 2);
        }

        return hasAnyStrafeOption();
    }

    private boolean isStrafeWalkable(Direction side) {
        return isWalkableAt(feetPos(side, 1));
    }

    private boolean isLaneTravelOpen(Direction dir) {
        return isWalkableAt(feetPos(dir, 1));
    }

    private boolean hasCropInDirection(Direction dir, int dist) {
        BlockPos check = cropPos(dir, dist);
        return isMelonPumpkinBlock(mc.world.getBlockState(check).getBlock());
    }

    private boolean isSolidInDirection(Direction dir, int dist) {
        return isBlockingState(mc.world.getBlockState(cropPos(dir, dist)));
    }

    private boolean hasImmediateWall(Direction side) {
        return isSolidInDirection(side, 1);
    }

    private boolean hasReachableSideAfterLaneChange(Direction laneDirection) {
        Direction left = rotateLeft(farmingDirection);
        Direction right = rotateRight(farmingDirection);
        BlockPos nextLaneFeet = feetPos(laneDirection, 1);

        return isWalkableAt(nextLaneFeet.offset(left, 1))
                || isWalkableAt(nextLaneFeet.offset(right, 1))
                || hasCropAt(nextLaneFeet.offset(left, 1).up())
                || hasCropAt(nextLaneFeet.offset(right, 1).up())
                || hasCropAt(nextLaneFeet.offset(left, 2).up())
                || hasCropAt(nextLaneFeet.offset(right, 2).up());
    }

    private boolean isWalkableAt(BlockPos feetPos) {
        var feetState = mc.world.getBlockState(feetPos);
        if (isBlockingState(feetState)) {
            return false;
        }

        var headState = mc.world.getBlockState(feetPos.up());
        if (isBlockingState(headState)) {
            return false;
        }

        var belowState = mc.world.getBlockState(feetPos.down());
        if (belowState.isAir()) {
            return false;
        }

        return !belowState.getFluidState().isOf(Fluids.WATER);
    }

    private boolean isBlockingState(net.minecraft.block.BlockState state) {
        if (state.isAir()) return false;
        if (state.getFluidState().isOf(Fluids.WATER)) return false;
        if (state.getBlock() instanceof TrapdoorBlock) return false;
        if (state.getBlock() instanceof SignBlock) return false;
        if (state.getBlock() instanceof DoorBlock) return false;
        return !isCropBlock(state.getBlock());
    }

    private boolean isCropBlock(Block block) {
        return block instanceof CropBlock || block instanceof NetherWartBlock;
    }
    private boolean hasCropAt(BlockPos pos) {
        return isMelonPumpkinBlock(mc.world.getBlockState(pos).getBlock());
    }

    private BlockPos cropPos(Direction dir, int dist) {
        return feetPos(dir, dist).up();
    }

    private BlockPos feetPos(Direction dir, int dist) {
        return new BlockPos(
                mc.player.getBlockX() + dir.getOffsetX() * dist,
                mc.player.getBlockY(),
                mc.player.getBlockZ() + dir.getOffsetZ() * dist
        );
    }

    private int getLaneTravelCoord() {
        return switch (farmingDirection.getAxis()) {
            case X -> mc.player.getBlockX();
            case Z -> mc.player.getBlockZ();
            default -> mc.player.getBlockX();
        };
    }

    private boolean isMelonPumpkinBlock(Block block) {
        return block == net.minecraft.block.Blocks.MELON || block == net.minecraft.block.Blocks.PUMPKIN;
    }

    private int findHoeSlot() {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }

            if (stack.getName().getString().toLowerCase().contains("dicer")) {
                return slot;
            }
            if (stack.getItem() instanceof AxeItem) {
                return slot;
            }

            }


        return -1;
    }

    private int findHotbarSlotContaining(String name) {
        String needle = name.toLowerCase();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }

            if (stack.getName().getString().toLowerCase().contains(needle)) {
                return slot;
            }
        }

        return -1;
    }

    private void equipHoeIfPresent() {
        if (hoeSlot != -1) {
            selectHotbarSlot(hoeSlot);
        }
    }

    private void selectHotbarSlot(int slot) {
        if (slot >= 0 && slot < 9) {
            mc.player.getInventory().setSelectedSlot(slot);
        }
    }

    private void lockView() {
        mc.player.setYaw(lockedYaw);
        mc.player.setPitch(lockedPitch);
    }

    private void changeState(State nextState) {
        if (currentState != nextState) {
            DebugUtils.log("Macro state changed from "
                    + (currentState != null ? currentState.name() : "IDLE")
                    + " to " + nextState.name());
        }

        currentState = nextState;
        stateDebounce = STATE_DEBOUNCE_TICKS;
        rowEndMissTicks = 0;
        alignTicks = 0;

        if (nextState == State.STARTING) {
            startTicks = 0;
        } else if (nextState == State.PREPARE) {
            prepareTicks = 0;
        }

        if (nextState != State.SWITCHING_LANE && nextState != State.DROPPING) {
            laneSwitchDirection = null;
        }

        if (nextState == State.LEFT) {
            strafeDirection = -1;
            nextRowState = null;
        } else if (nextState == State.RIGHT) {
            strafeDirection = 1;
            nextRowState = null;
        }
    }

    private float directionToYaw(Direction dir) {
        return switch (dir) {
            case SOUTH -> 0f;
            case WEST -> 90f;
            case NORTH -> 180f;
            case EAST -> -90f;
            default -> 0f;
        };
    }

    private Direction rotateRight(Direction dir) {
        return switch (dir) {
            case NORTH -> Direction.EAST;
            case EAST -> Direction.SOUTH;
            case SOUTH -> Direction.WEST;
            case WEST -> Direction.NORTH;
            default -> dir;
        };
    }

    private Direction rotateLeft(Direction dir) {
        return switch (dir) {
            case NORTH -> Direction.WEST;
            case WEST -> Direction.SOUTH;
            case SOUTH -> Direction.EAST;
            case EAST -> Direction.NORTH;
            default -> dir;
        };
    }

    private void releaseMovement() {
        mc.options.forwardKey.setPressed(false);
        mc.options.backKey.setPressed(false);
        mc.options.leftKey.setPressed(false);
        mc.options.rightKey.setPressed(false);
    }

    private void releaseAll() {
        releaseMovement();
        setAttackPressed(false);
        mc.options.sprintKey.setPressed(false);
    }

    private void setAttackPressed(boolean pressed) {
        InputUtil.Key boundKey = InputUtil.fromTranslationKey(mc.options.attackKey.getBoundKeyTranslationKey());
        KeyBinding.setKeyPressed(boundKey, pressed);
        mc.options.attackKey.setPressed(pressed);
        attackHeldByMacro = pressed;
    }

    private void forceAttackHold() {
        setAttackPressed(true);
    }

    private void clickAttackOnce() {
        InputUtil.Key boundKey = InputUtil.fromTranslationKey(mc.options.attackKey.getBoundKeyTranslationKey());
        KeyBinding.onKeyPressed(boundKey);
        KeyBinding.setKeyPressed(boundKey, false);
        mc.options.attackKey.setPressed(false);
        attackHeldByMacro = false;
    }

    private boolean isActiveFarmingState() {
        return currentState == State.LEFT
                || currentState == State.RIGHT
                || currentState == State.SWITCHING_LANE
                || currentState == State.DROPPING
                || currentState == State.ALIGN;
    }

    public String getStateName() {
        return currentState != null ? currentState.name() : "IDLE";
    }

    @Override
    public boolean supportsRotationFailsafe() {
        return currentState != null;
    }

    @Override
    public float getExpectedYaw() {
        return lockedYaw;
    }

    @Override
    public float getExpectedPitch() {
        return lockedPitch;
    }

    @Override
    public boolean shouldIgnoreTeleportFailsafe() {
        return currentState == null
                || currentState == State.STARTING
                || currentState == State.DROPPING
                || pendingRestartAfterRewarp
                || rewarpCooldownTicks > 0;
    }

    @Override
    public boolean shouldIgnoreRotationFailsafe() {
        return currentState == null
                || currentState == State.STARTING
                || RotationHelper.isActive()
                || pendingRestartAfterRewarp;
    }

    private record CropScanResult(Direction direction, int directionCount, int cropTypeCount) {
    }
}
