package thaumcraft.port.service;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import thaumcraft.port.research.*;

/** Same recursive parent, discovery and sibling path as the original cheat-sheet command. */
public final class CheatSheetResearch {
    public static void synchronizeSiblings(ServerPlayer player){
        var state=ResearchStorage.get(player.getServer()).player(player.getUUID());
        for(var entry:ResearchCatalog.all())if(state.isResearchKnown(entry.key()))for(String sibling:entry.siblings())
            if(!state.isResearchKnown(sibling))ResearchProgress.completeResearch(player,sibling);
    }
    public static void grantAll(ServerPlayer player){for(var entry:ResearchCatalog.all())grant(player,entry.key(),new HashSet<>());}
    private static String key(String expression){String key=expression.startsWith("~")?expression.substring(1):expression;int at=key.indexOf('@');return at<0?key:key.substring(0,at);}
    private static void grant(ServerPlayer player,String expression,Set<String> visiting){
        String key=key(expression);var storage=ResearchStorage.get(player.getServer());var state=storage.player(player.getUUID());
        if(state.knows(key)||!visiting.add(key))return;
        var entry=ResearchCatalog.get(key);
        if(entry!=null){
            for(String parent:entry.parents())grant(player,parent,visiting);
            for(var stage:entry.stages())for(String discovery:ResearchCatalog.strings(stage,"required_research"))ResearchProgress.completeResearch(player,key(discovery));
        }
        ResearchProgress.completeResearch(player,key);
        for(var other:ResearchCatalog.all())for(var stage:other.stages())if(ResearchCatalog.strings(stage,"required_research").contains(key)){
            state.setResearchFlag(other.key(),ResearchState.ResearchFlag.PAGE);storage.setDirty();break;
        }
        if(entry!=null)for(String sibling:entry.siblings())grant(player,sibling,visiting);
        visiting.remove(key);
    }
    private CheatSheetResearch(){}
}
