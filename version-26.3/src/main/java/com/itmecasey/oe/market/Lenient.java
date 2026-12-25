package com.itmecasey.oe.market;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;

/** A list that leaves out what cannot be read, such as things from a mod that is gone, instead of losing everything. */
public final class Lenient {
    private static final Logger LOG = LogUtils.getLogger();

    private Lenient() {
    }

    public static <A> Codec<List<A>> list(Codec<A> codec) {
        return Codec.of(codec.listOf(), new Decoder<>() {
            @Override
            public <T> DataResult<Pair<List<A>, T>> decode(DynamicOps<T> ops, T input) {
                return Codec.PASSTHROUGH.listOf().decode(ops, input).map(read -> read.mapFirst(all -> {
                    List<A> out = new ArrayList<>();
                    for (Dynamic<?> one : all) {
                        codec.parse(one).resultOrPartial(problem -> LOG.error("Left out: {}", problem)).ifPresent(out::add);
                    }
                    return out;
                }));
            }
        });
    }
}
