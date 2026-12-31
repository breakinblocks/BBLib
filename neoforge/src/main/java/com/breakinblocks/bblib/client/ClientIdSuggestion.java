package com.breakinblocks.bblib.client;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.SerializableCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

final class ClientIdSuggestion implements SerializableCustomSuggestion {
    private final Supplier<? extends Collection<Identifier>> ids;
    private final Type<ClientIdSuggestion> type = SerializableCustomSuggestion.singletonType(this);

    ClientIdSuggestion(Supplier<? extends Collection<Identifier>> ids) {
        this.ids = ids;
    }

    @Override
    public Type<ClientIdSuggestion> type() {
        return type;
    }

    @Override
    public CompletableFuture<Suggestions> generate(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        for (Identifier id : ids.get()) {
            builder.suggest(id.toString());
        }
        return builder.buildFuture();
    }
}
