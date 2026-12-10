package com.binaris.wizardry.api.content.item;

import com.binaris.wizardry.api.content.spell.Element;
import net.minecraft.world.item.ItemStack;

/// Interface for items that have an associated element value. This is typically used for items that can store or
/// manipulate elemental things, like wands, armor, and other magical items.
public interface IElementValue {
    /// Gets the element associated with this item.
    ///
    /// @return The element of the item.
    Element getElement();

    /// Gets the element of this specific stack. Used when spell bonuses are worked out for a cast, so an item can
    /// change its element per stack (for example from the spell it has selected). Defaults to [#getElement()].
    ///
    /// @param stack The stack of this item.
    /// @return The element of the stack.
    default Element getElement(ItemStack stack) {
        return getElement();
    }

    /// Determines if this item is valid for use in a receptacle.
    ///
    /// @deprecated Will be removed in a future version. Receptacle placement is now determined
    ///             entirely by the imbuement altar recipes: an item can be placed if it is used as
    ///             a receptacle ingredient in any recipe. Check {@code ImbuementAltarRecipe.isReceptacleItem}
    ///             instead of consulting this method.
    /// @return true if the item can be used in a receptacle, false otherwise.
    @Deprecated(forRemoval = true)
    boolean validForReceptacle();
}
