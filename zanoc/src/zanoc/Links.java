package zanoc;

/** What to say between one event and the one that caused it, when somebody asks why. */
final class Links {
    private Links() {
    }

    private static String say(Event e, String... ways) {
        int h = (e.id + 7) * 0x9E3779B1;
        return ways[Math.floorMod(h ^ (h >>> 13), ways.length)];
    }

    private static String he(Person p) {
        return p == null ? "They" : p.man() ? "He" : "She";
    }

    private static String him(Person p) {
        return p == null ? "them" : p.man() ? "him" : "her";
    }

    private static String his(Person p) {
        return p == null ? "their" : p.man() ? "his" : "her";
    }

    static String why(Event e, Event c) {
        Person a = e.who(0), b = e.who(1);
        int years = Math.max(0, (e.day - c.day) / 365);
        String ago = years < 2 ? "" : ", " + Telling.number(years) + " years before";
        switch (e.kind) {
            case STOPPED:
                return "The cow had lain down.";
            case SPRING_FOUND:
                return "Twenty-three people and one cow were thirsty.";
            case STONE_SET:
                return "There were four households on one meadow, and their animals did not know each other.";
            case BARLEY:
                return c.kind == Kind.COW ? "And the cow was in no hurry either." : "The mother could not travel yet.";
            case CART_BROKEN:
                return c.kind == Kind.BIRTH ? "There was a baby, and nowhere to put her down." : "There was barley in the ground by then, so nobody needed a cart before August.";
            case PASS_CLOSED:
                return "They had waited for the barley, and after the barley it was too late.";
            case SUN_GONE:
                return "It was the cow who chose the meadow, and she had not looked up.";
            case SUN_BACK:
                return "It had been gone since November.";
            case SUN_FEAST:
                return "They had never forgotten the first time.";
            case BIRTH:
                return switch (c.kind) {
                    case MARRIAGE, MARRIED_IN -> say(e, "There had been a wedding.", "Two people had married" + ago + ".", "It began with a wedding.");
                    case ELOPEMENT -> "Two people had run away one night" + ago + ".";
                    case STOPPED -> "They had stopped for the night, and she could not have gone further in any case.";
                    case COW -> "The cow had lain down first.";
                    case RETURNED -> "Two people had driven up here with a van and a dog.";
                    default -> "It goes back to this.";
                };
            case DEATH:
                return death(e, c, a, years, ago);
            case FELL_ILL:
                return c.kind == Kind.FELL_ILL ? "It was going round. " + Telling.first(c.who(0)) + " had it already." : "It had come up from outside.";
            case SICKNESS:
                return switch (c.kind) {
                    case CAME_HOME, RETURNED -> "Somebody had just come home.";
                    case MARRIAGE, MARRIED_IN -> "There had been a wedding, with guests from over the hill.";
                    case PEDDLER -> "The peddler had coughed all evening.";
                    default -> "Somebody had come up from below.";
                };
            case MARRIAGE:
                return marriage(e, c, a);
            case MARRIED_IN:
                return c.kind == Kind.DEATH ? "Her father had died, and there was no man left in that house." : "There was a daughter in that house, and no son.";
            case MARRIED_OUT:
                return switch (c.kind) {
                    case MARRIAGE -> "A woman from there had married into this village, and she had a brother.";
                    case REFUSED -> "There was somebody here she had wanted, so she was sent where he was not.";
                    case FOUNDLING -> "Nobody could say whose child she was, so it had to be somebody from further off.";
                    default -> say(e, "She was a daughter, and daughters went.", "She had been born here, which meant that she would live somewhere else.");
                };
            case WIDOW_BACK:
                return "She had gone there as a bride" + ago + ".";
            case LOVE:
                return switch (c.kind) {
                    case DEATH -> say(e, "It began at a funeral, where nobody watches the young.", "They had stood on the same side of an open grave.");
                    case MARRIAGE, MARRIED_IN, ELOPEMENT -> "It began at somebody else's wedding, as it usually does.";
                    case MET -> "It began with a conversation.";
                    case LOVE -> "It had never quite stopped.";
                    case REFUSED -> "They had been told no. It had made no difference to what they felt.";
                    case PHOTOGRAPH -> "They had been told to stand close together and not move.";
                    case STOPPED -> "They had been on the same road.";
                    case RESCUE -> "One had pulled the other out.";
                    default -> "It goes back to this.";
                };
            case FRIENDSHIP:
                return switch (c.kind) {
                    case DEATH -> say(e, "They had walked home from the same funeral.", "They had stood next to each other at a funeral.");
                    case MARRIAGE, MARRIED_IN, ELOPEMENT -> say(e, "They had sat at the same table at a wedding.", "They had been the last two still dancing.", "They had carried benches back from the same wedding.");
                    case MET -> "They had got talking once.";
                    case PHOTOGRAPH -> "They had been told to stand still, side by side.";
                    case RESCUE -> "One had pulled the other out.";
                    default -> "It goes back to this.";
                };
            case MET:
                return switch (c.kind) {
                    case SPRING_FOUND -> "There was one spring, and it filled slowly.";
                    case SPRING_MOVED -> "The spring had moved, and everyone had to go and look.";
                    case MILL_BUILT -> "There was a mill, and one always had to wait.";
                    case CHURCH_BUILT -> "There was a church, with a low wall in the sun.";
                    case BRIDGE_BUILT -> "There was a bridge, and it was narrow.";
                    case SCHOOL_OPENED -> "There was a school, with too few benches.";
                    case BARLEY -> "There was barley to cut, as there had been since the first summer.";
                    case PASS_CLOSED -> "The pass was closed, as it had been every winter since the first.";
                    case ROAD -> "There was a road by then, and a bus that was always late.";
                    case TELEVISION -> "There was one television.";
                    case SIGNAL -> "It was the only place where a telephone would work.";
                    default -> "They lived in the same place, on account of one evening in 1726.";
                };
            case REFUSED:
                return c.kind == Kind.LOVE ? "Somebody had asked." : "The two houses were not on speaking terms.";
            case ELOPEMENT:
                return c.kind == Kind.REFUSED ? "They had been told no." : "They had made up their minds long before anyone was asked.";
            case COMPANIONS:
                return "They had known since then.";
            case SWORN:
                return c.kind == Kind.DEATH ? "The last man of that house was dead." : "She had been born, and no brother after her.";
            case ADOPTED:
                return c.kind == Kind.FOUNDLING ? "The child was there." : "There was nobody left at home to light the fire.";
            case FOUNDLING:
                return c.kind == Kind.MILL_BUILT ? "There was a mill, which is warm at night and has no dog." : "There was a church, which has a step and no dog.";
            case QUARREL:
                return quarrel(e, c, ago);
            case BLOW, KILLING:
                return switch (c.kind) {
                    case BLOW -> "There had already been one blow, and it was owed.";
                    case KILLING -> "There was blood between the houses.";
                    case ELOPEMENT -> "A daughter had been taken, and it had not been forgiven.";
                    case REFUSED -> "A no had been said" + ago + ", and remembered.";
                    default -> say(e, "It had been coming since then.", "This is what it was about.");
                };
            case EXILE:
                return "After that he could not stay.";
            case RECONCILED:
                return switch (c.kind) {
                    case DEATH -> "There was a funeral.";
                    case HELP -> "One of them had helped the other when it counted.";
                    case RESCUE -> "Somebody's life had been saved.";
                    case REFUSED -> "It had begun with a no.";
                    case ELOPEMENT -> "It had begun with a stolen daughter.";
                    case BLOW -> "It had come to blows.";
                    default -> say(e, "It had begun with this" + ago + ".", "This was the quarrel" + (years > 20 ? ", as far as anyone could reconstruct it." : "."));
                };
            case GODFATHER_PEACE:
                return switch (c.kind) {
                    case BIRTH -> "There was a child to be christened.";
                    case ELOPEMENT -> "There was a stolen daughter to be forgiven.";
                    case BLOW -> "There was a blow to be forgotten.";
                    case REFUSED -> "There was an old no to be taken back.";
                    case EXILE -> "The man who did it was gone, and it had to end somewhere.";
                    case KILLING -> "There was blood to be closed.";
                    default -> "There was a quarrel to be buried.";
                };
            case RESCUE:
                return switch (c.kind) {
                    case AVALANCHE -> "The snow had come down.";
                    case FLOOD -> "The water was up.";
                    case WOLVES -> "The wolves were among the houses.";
                    default -> "There was no time to think about it.";
                };
            case HELP:
                return switch (c.kind) {
                    case HUNGER -> "The flour had run out in that house.";
                    case FIRE -> "The house had burned.";
                    case AVALANCHE -> "The house was under the snow.";
                    default -> "They needed it.";
                };
            case DOOR_CLOSED:
                return "The flour had run out, and somebody had to go and ask.";
            case HOUSE_BUILT:
                return switch (c.kind) {
                    case SPLIT -> say(e, "There was no staying where they were.", "They needed a roof of their own.");
                    case BARLEY -> "The barley was up, and somebody had to wait for it under a roof.";
                    case CART_BROKEN -> "There was no longer a cart to leave with.";
                    case ELOPEMENT -> "Neither family would have them in.";
                    case BIRTH -> "There was a baby, and it had started to rain.";
                    case COW -> "The cow was not going anywhere.";
                    case FIRE -> "The old one had burned.";
                    case AVALANCHE -> "The old one was under the snow.";
                    default -> "They needed one.";
                };
            case SPLIT:
                return switch (c.kind) {
                    case BIRTH -> "There was one child more than the table could take.";
                    case DEATH, NEWS_OF_DEATH -> "The father had died, and there was something to divide.";
                    default -> "Things had been said that could not be unsaid across a table.";
                };
            case HOUSE_EMPTY:
                return switch (c.kind) {
                    case DEATH -> say(e, "There had been one person left in it.", "The last one had died.");
                    case MARRIAGE, MARRIED_IN, MARRIED_OUT, ELOPEMENT -> "The last one had married out of it.";
                    case MISSING -> "The one it was waiting for did not come.";
                    case ADOPTED -> "The children had been taken to another house.";
                    case TEACHER_LEFT -> "The teacher had gone.";
                    default -> say(e, "They had gone.", "Everyone in it had left.");
                };
            case HOUSE_REOPENED:
                return switch (c.kind) {
                    case SPLIT -> "They needed a roof, and there was one with nobody under it.";
                    case RETURNED, CAME_HOME -> "Somebody had come back.";
                    default -> "It had been standing empty since then.";
                };
            case ROOF_FELL:
                return c.kind == Kind.HOUSE_EMPTY ? "Nobody had lived there since then." : "There was more snow on it than it could hold.";
            case FIRE:
                return "There was a storm.";
            case CHURCH_BUILT:
                return c.kind == Kind.SICKNESS ? "There had been an illness, and they had promised something if it stopped." : "There were graves by then, and somebody ought to watch over them.";
            case BELL_HUNG:
                return "There was a church, and it had nothing to say.";
            case BELL_RECAST:
                return c.kind == Kind.BELL_CRACKED ? "It had been saying tock since then." : "Somebody had come home with money.";
            case BELL_CRACKED:
                return "It was that sort of winter.";
            case BELL_BURIED:
                return "There was a war, and wars are hungry for bronze.";
            case BELL_DUG_UP, BELL_FOUND:
                return c.kind == Kind.EARTHQUAKE ? "The ground had moved." : "It had been in the ground since then, and the men who knew where were " + (c.kind == Kind.BELL_BURIED && e.kind == Kind.BELL_FOUND ? "dead." : "not all dead.");
            case MILL_BUILT:
                return c.kind == Kind.MILL_LOST ? "The old one had gone downstream." : "There had been barley here since the first summer, and no way to grind it.";
            case MILL_LOST, BRIDGE_LOST:
                return "The stream had come up.";
            case MILL_CLOSED:
                return "There were wires in the valley by then, and flour in paper bags.";
            case BRIDGE_BUILT:
                return switch (c.kind) {
                    case BRIDGE_LOST -> "The old one had gone down the river.";
                    case MILL_BUILT -> "There was a mill, and it stood on the other side.";
                    default -> "They had stopped on one side of the water, and the hay was on the other.";
                };
            case PRIEST_CAME:
                return c.kind == Kind.DEATH ? "The old priest had died." : "There was a church with nobody in it.";
            case BOOK_BEGUN:
                return "There was a priest now, and priests write things down.";
            case BOOK_PASSED:
                return switch (c.kind) {
                    case DEATH -> "The one who kept it had died.";
                    case PRIEST_CAME -> "There was a new priest.";
                    case TEACHER_CAME -> "There was a teacher, and a teacher can spell.";
                    case CALLED_UP -> "The one who kept it had been called up.";
                    default -> "The one who kept it had gone away.";
                };
            case SCHOOL_OPENED:
                return c.kind == Kind.LAMP_LIT ? "They had once lost a man who could not have written to say where he was." : "There was money in the village, for once.";
            case SCHOOL_CLOSED:
                return "The families had gone, and had taken the children with them.";
            case TEACHER_CAME:
                return "There was a school.";
            case TEACHER_LEFT:
                return c.kind == Kind.SCHOOL_CLOSED ? "There was nobody left to teach." : "It was only ever meant to be for a year or two.";
            case VACCINE:
                return "There was a teacher now, and the teacher had a needle.";
            case FLOOD:
                return "There was a whole winter's snow to get rid of.";
            case AVALANCHE:
                return "There was more snow on the slope than the slope could hold.";
            case WOLVES:
                return "The snow had driven them down.";
            case HUNGER:
                return switch (c.kind) {
                    case DROUGHT -> "It had not rained that summer.";
                    case HAIL -> "The hail had taken the barley.";
                    case NO_SUMMER -> "There had been no summer to grow it in.";
                    default -> "The winter was longer than the flour.";
                };
            case SPRING_DRIED:
                return "The ground had moved.";
            case SPRING_MOVED:
                return "It had to come out somewhere.";
            case POTATOES:
                return "There had been a hungry spring, and somebody had heard of something that grows under the ground.";
            case CALLED_UP:
                return "There was a war, and a list.";
            case CAME_HOME:
                return c.kind == Kind.MISSING ? he(a) + " had been counted among the missing." : he(a) + " had been gone since then.";
            case MISSING:
                return he(a) + " had been called up.";
            case LETTER, MONEY:
                return he(a) + " had gone away" + ago + ".";
            case LEFT:
                return left(e, c, a);
            case RETURNED:
                return c.kind == Kind.RECORDING_HEARD ? "There was a song " + he(a).toLowerCase() + " could not get rid of."
                        : he(a) + " had left" + ago + ". It was supposed to be for a year or two.";
            case NEWS_OF_DEATH:
                return he(a) + " had gone away" + ago + ", which is why it was news.";
            case PEDDLER:
                return "There was money in the village, and peddlers can smell it.";
            case PHOTOGRAPH:
                return "The sky had not gone dark for two nights.";
            case COLLECTOR:
                return switch (c.kind) {
                    case LAMP_LIT, LAMP_PASSED -> "There was a light in a window. It was the only one that could be seen from the pass.";
                    case SONG_SUNG -> "The song had been there since the first night.";
                    default -> "There was something there to be sung.";
                };
            case RECORDING_HEARD:
                return c.kind == Kind.COLLECTOR ? "There was a recording." : "Somebody in the family had left a village and never talked about it.";
            case ROAD:
                return "The wires had come first, and wires need somebody to come and mend them.";
            case TELEVISION:
                return "There was something to plug it into.";
            case SIGNAL:
                return "There was a grave there, on the one spot that can see the mast.";
            case HELICOPTER:
                return "There were three metres of snow on the road.";
            case CABLE:
                return "Somebody had come back who needed one.";
            case SURVEYOR:
                return "There was a village here, and it was on no map.";
            case LAMP_LIT:
                return "He had not come back with the others.";
            case LAMP_PASSED:
                return switch (c.kind) {
                    case LAMP_LIT -> "Somebody had lit it" + ago + " and it had not been allowed to go out.";
                    case LAMP_PASSED -> "It had come to that window the same way.";
                    case DEATH -> "The one who lit it had died.";
                    case CALLED_UP -> "The one who lit it had been called up.";
                    default -> "The one who lit it was going away.";
                };
            case CRADLE_PASSED:
                return "There was a child, and in the whole village there was one cradle.";
            case STONE_MOVED:
                return c.kind == Kind.STONE_SET ? "It had been set crooked to begin with." : say(e, "It had been moved before.", "The last time, it had gone the other way, or so they said.", "Somebody had moved it first. Somebody always had.");
            case STONE_SETTLED:
                return "It had been moved for the last time.";
            case CLOCK:
                return c.kind == Kind.PEDDLER ? "A peddler had one." : "He had come home from the war, and it was in his coat.";
            case STILL:
                return "There was money in the house.";
            case SOLD:
                return "There was no flour, and this was what they had.";
            case COW_LINE:
                return c.kind == Kind.COW ? "Her mother was Šara, who lay down." : say(e, "She had a mother, who was also somebody's daughter.", "Her mother.", "This was her mother.");
            case TREE_PLANTED:
                return "There was a child to plant it for.";
            case TREE_FELLED:
                return c.kind == Kind.DEATH ? he(a) + " had died." : "It had been planted for that. Nobody says so at the time.";
            case TREE_FELL:
                return c.kind == Kind.LIGHTNING ? "There was a storm." : "Somebody had planted it" + ago + ".";
            case SONG_SUNG:
                return c.kind == Kind.COW ? "The cow had to be kept lying down, now that she had decided on it." : "And there was a baby.";
            case VERSE_ADDED:
                return c.kind == Kind.LEFT || c.kind == Kind.CALLED_UP ? "Somebody had gone down that road." : c.kind == Kind.BIRTH ? "The child could not hear." : "It had happened" + (years < 2 ? "" : " " + Telling.number(years) + " years before") + ", and it had stayed with her.";
            case VERSE_LOST:
                return c.kind == Kind.VERSE_ADDED || c.kind == Kind.SONG_SUNG ? "Somebody had made it up" + ago + "." : "Nobody had asked " + him(a) + " to sing it again while there was time.";
            case VERSE_RETURNED:
                return c.kind == Kind.RECORDING_HEARD ? "It was on the recording." : "Somebody had made it up" + ago + ".";
            case TONIGHT:
                return c.kind == Kind.BIRTH ? "And there is a child in the valley again." : "Somebody still lights the lamp.";
            default:
                return "It goes back to this.";
        }
    }

    private static String death(Event e, Event c, Person a, int years, String ago) {
        return switch (c.kind) {
            case FELL_ILL -> he(a) + " had caught it.";
            case BIRTH -> years > 60 ? say(e, "Nothing in particular. " + he(a) + " had been born, and in the end that is enough.", he(a) + " had been born" + ago + ". There is no other cause on record.",
                    "No reason was needed. " + he(a) + " had been alive for a long time.") : he(a) + " had only just been born.";
            case STOPPED -> he(a) + " had stopped here for one night" + ago + ".";
            case MARRIAGE, MARRIED_IN -> he(a) + " had come here to be married" + ago + ", and had not left since.";
            case CALLED_UP -> he(a) + " had been called up.";
            case HUNGER -> "There was no bread in that house.";
            case HARD_WINTER, GREAT_SNOW -> say(e, "The winter did not help.", "It was a bad winter to be weak in.");
            case DEATH, NEWS_OF_DEATH -> "The other one had gone first.";
            case WOLVES -> "The wolves had come down.";
            case HOUSE_BUILT -> "Somebody was building, and needed beams.";
            case LIGHTNING -> "There was a storm.";
            case WIDOW_BACK, RETURNED -> he(a) + " had come back here to live.";
            case DROUGHT -> "It was a dry year. The goats went higher to find grass, and people went after them.";
            case KILLING -> "It was not an accident.";
            case PRIEST_CAME -> "He had come here to bury people, and in time it was his turn.";
            case TEACHER_CAME -> he(a) + " had come here for a year or two" + ago + ".";
            case BRIDGE_LOST -> "There was no bridge that year.";
            case FIRE -> "The house had burned.";
            case AVALANCHE -> "The snow had come down on the house.";
            case FOUNDLING -> he(a) + " had been found here" + ago + ", and here is where it ended.";
            case ROAD -> "There was a road by then.";
            default -> "It goes back to this.";
        };
    }

    private static String marriage(Event e, Event c, Person man) {
        return switch (c.kind) {
            case LOVE -> say(e, "They had been in love since then.", "It had been settled between the two of them for some time.");
            case MARRIAGE -> e.what.equals("from outside") ? say(e, "Another bride had come from there, and had sent word that it was bearable.", "There was already a woman from there in the village, and she had a cousin.") : "They had met at a wedding.";
            case MARRIED_IN, ELOPEMENT -> "They had met at a wedding.";
            case DEATH -> man != null && c.who(0) == man.mother ? "There was nobody left in that house to bake." : "They had met at a funeral.";
            case BIRTH -> say(e, "He had been born, and it was time.", "He was a son, and sons married.");
            case STOPPED -> "He had only stopped here for the night, but by now it was time to marry.";
            case MET -> "They had got talking.";
            case ROAD -> "There was a road by then, so it was possible to meet somebody from elsewhere.";
            case PHOTOGRAPH -> "They had been told to stand close together.";
            default -> "It goes back to this.";
        };
    }

    private static String quarrel(Event e, Event c, String ago) {
        return switch (c.kind) {
            case DEATH -> "It was at a funeral.";
            case MARRIAGE, MARRIED_IN, ELOPEMENT -> e.what.equals("wedding") ? "It was at a wedding, and there had been wine." : "A daughter had been taken without asking.";
            case QUARREL -> say(e, "It was not the first.", "There had been this, too.", "Neither of them had forgotten this.");
            case DROUGHT -> "It had not rained, and there was not enough water for everyone.";
            case SPRING_FOUND -> "There was one spring.";
            case SPRING_MOVED -> "The spring came up in somebody's cellar now.";
            case STONE_MOVED -> "The stone was not where it had been.";
            case STONE_SET -> "There was a stone, and it had been set crooked.";
            case BLOW -> "There had been a blow" + ago + ".";
            case RESCUE -> "One owed the other a life, and that is tiring for both.";
            case RECONCILED, GODFATHER_PEACE -> "They had made peace, which meant that they were talking.";
            case REFUSED -> "A no had been said" + ago + ".";
            case HELP -> "One had helped the other, and mentioned it once too often.";
            case DOOR_CLOSED -> "A door had been closed in a hungry year.";
            default -> "It goes back to this.";
        };
    }

    private static String left(Event e, Event c, Person a) {
        return switch (c.kind) {
            case LETTER -> say(e, "There had been a letter.", "Somebody had written to say that it was possible.");
            case LEFT -> "The others were going.";
            case BIRTH -> e.year() < 1945 ? say(e, "There were too many of them for one field.", "There were brothers, and there was one field.") : say(e, "Being born here was the reason, more or less.", "There was nobody of that age left to talk to.");
            case ROAD -> say(e, "There was a road by then, and it goes both ways.", "The road had been built so that people could come here.");
            case HUNGER -> "There was no bread.";
            case EARTHQUAKE -> "The ground had moved, and after that they did not trust it.";
            case MARRIAGE, MARRIED_IN -> he(a) + " had come here from somewhere else, and so knew that it was possible to go.";
            case REFUSED -> "Somebody had said no.";
            case WIDOW_BACK -> he(a) + " had gone away once before.";
            case STOPPED -> he(a) + " had been meaning to leave in the morning since 1726.";
            case SCHOOL_OPENED -> "The school had taught " + him(a) + " to read, and everything there was to read was about somewhere else.";
            case DEATH -> "There was nobody left here to look after " + his(a) + " supper.";
            case FIRE -> "The house had burned.";
            default -> "It goes back to this.";
        };
    }
}
