package com.breakinblocks.bblib.integration.jei;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.ui.core.PositionedIngredient;
import com.breakinblocks.bblib.ui.core.UiRoot;
import com.breakinblocks.bblib.ui.geom.Rect;
import com.breakinblocks.bblib.ui.screen.BBContainerScreen;
import com.breakinblocks.bblib.ui.screen.BBLibCursor;
import com.breakinblocks.bblib.ui.screen.BBScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.fabric.constants.FabricTypes;
import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.fabric.ingredients.fluids.JeiFluidIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import com.breakinblocks.bblib.fluid.FluidStack;
import com.breakinblocks.bblib.fluid.FabricFluids;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@JeiPlugin
public class BBJeiPlugin implements IModPlugin {
    @Nullable
    public static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return BBLib.id("jei");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGlobalGuiHandler(new IGlobalGuiHandler() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(double mouseX, double mouseY) {
                UiRoot root = BBLibCursor.rootOf(Minecraft.getInstance().screen);
                if (root == null) return Optional.empty();
                return root.ingredientUnderMouse().flatMap(BBJeiPlugin::toClickable);
            }
        });
        registration.addGhostIngredientHandler(BBScreen.class, new GhostHandler<>());
        registration.addGhostIngredientHandler(BBContainerScreen.class, new GhostHandler<>());
    }

    private static final class GhostHandler<T extends Screen> implements IGhostIngredientHandler<T> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(T screen, ITypedIngredient<I> ingredient, boolean doStart) {
            UiRoot root = BBLibCursor.rootOf(screen);
            List<Target<I>> targets = new ArrayList<>();
            if (root == null) return targets;
            Object raw = toUiIngredient(ingredient.getIngredient());
            for (UiRoot.GhostTarget ghost : root.ghostTargets()) {
                if (!ghost.target().acceptsGhost(raw)) continue;
                Rect r = ghost.screenRect();
                targets.add(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return new Rect2i(r.x(), r.y(), r.w(), r.h());
                    }

                    @Override
                    public void accept(I accepted) {
                        ghost.target().acceptGhost(toUiIngredient(accepted));
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {
        }
    }

    private static Object toUiIngredient(Object ingredient) {
        return ingredient instanceof IJeiFluidIngredient fluid ? FabricFluids.fromVariant(fluid.getFluidVariant(), fluid.getAmount()) : ingredient;
    }

    private static Optional<IClickableIngredient<?>> toClickable(PositionedIngredient positioned) {
        if (runtime == null) return Optional.empty();
        Object ingredient = positioned.ingredient();
        Rect r = positioned.screenRect();
        Rect2i area = new Rect2i(r.x(), r.y(), r.w(), r.h());
        if (ingredient instanceof ItemStack stack && !stack.isEmpty()) {
            return typed(VanillaTypes.ITEM_STACK, stack, area);
        }
        if (ingredient instanceof FluidStack fluid && !fluid.isEmpty()) {
            return typed(FabricTypes.FLUID_STACK, new JeiFluidIngredient(FabricFluids.toVariant(fluid), FabricFluids.toDroplets(fluid.getAmount())), area);
        }
        return Optional.empty();
    }

    private static <T> Optional<IClickableIngredient<?>> typed(IIngredientType<T> type, T value, Rect2i area) {
        return runtime.getIngredientManager().createTypedIngredient(type, value).map(typed -> new IClickableIngredient<T>() {
            @Override
            public ITypedIngredient<T> getTypedIngredient() {
                return typed;
            }

            @Override
            public Rect2i getArea() {
                return area;
            }
        });
    }
}
