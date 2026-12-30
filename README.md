# I EXIST

**Paper 1.21.11 · Java 21 · Plugin version 1.1.1**

Hidden players leave clues in the world. Their friends use `/guess <name>` to identify them and bring them back. Players can join with a standard Minecraft client.

## Build and install

1. Install JDK 21 and Maven. Run `mvn clean package` in the directory containing `pom.xml`.
2. Stop the server and copy `target/IExist-1.1.1.jar` into `plugins/`. Remove any older IExist JAR first.
3. Start the server. The plugin creates `plugins/IExist/config.yml`. It saves player UUIDs, hidden status and cooldown deadlines in `state.yml`. Time spent offline counts toward cooldowns.
4. To play in English, set `language: en` in the config and run `/exist reload`.
5. With two or more players online, run `/exist start <name>` as an operator or from the console. Use regular accounts for participants.

## Language and chat

The server-wide language controls both the interface and the writing rules for hidden players. The same filter applies to their group chat, private messages and signs.

| Code | Language | Writing rule |
| --- | --- | --- |
| `en` | English | Players can write in English but cannot type their own username. |
| `ru` | Russian (default) | Latin letters are blocked. |
| `uk` | Ukrainian | Latin letters are blocked. |

The English filter matches the full username without regard to case. It checks fragments separated by spaces or punctuation within one message or across the lines of one sign. It does not combine separate messages. Missing or unknown language codes fall back to Russian. The plugin adds the language key to older configurations.

Hidden players can see one another in the world. Their names are hidden above their heads and in TAB. They can read public chat, but only other hidden players can read their group messages. Their chat names appear scrambled.

## Commands

| Command | Purpose |
| --- | --- |
| `/guess <name>` | A visible player can bring back a hidden player who is online. A wrong guess starts a five-minute cooldown. |
| `/exist timer` | Check the next guess or the remaining time for each hidden action. |
| `/gmsg <message>` | Aim at another hidden player within 16 blocks and send a private message. Alias — `/whisperghost`. |

Hidden players have access to the commands above that apply to their role and a filtered player list. The plugin restricts other commands to limit ways around chat rules.

Operators and users with `iexist.admin` can run these commands. The server console can also run them.

| Command | Purpose |
| --- | --- |
| `/exist start <name>` | Hide an online player. |
| `/exist stop <name>` | Restore an online player. |
| `/exist status` | Show the total hidden count and list the hidden players online. |
| `/exist reload` | Reload settings. Existing cooldowns keep their deadlines. |

## Gameplay defaults

The action bar shows available actions in mint and remaining times in gold. Each action has its own cooldown.

| Action | Config key | Default |
| --- | --- | --- |
| Place a block or empty a bucket | `place` | 3 minutes |
| Break a block or fill a bucket | `break` | 5 minutes |
| Place a sign | `sign` | 10 minutes |
| Finish writing a new sign | `write` | 60 seconds |
| Retry a wrong guess | `guess` | 5 minutes |

Late or rejected sign text leaves the sign blank. Hidden players cannot edit existing signs or place multiple blocks with one item, such as a door. They can use existing doors and levers. Cooldowns track direct actions only.

Hidden players cannot directly attack visible players. The plugin blocks melee attacks, projectiles and other damage that Paper attributes to the hidden attacker. Environmental damage without an attributed attacker can still occur. Combat between players with the same visibility status is unchanged.

## Visual effects

- **Light flicker.** After a random delay of 60–600 seconds, movement near a suitable light triggers a flicker. One to three lights within three blocks change appearance for 6–16 ticks. The effect is client-side and leaves blocks and redstone unchanged. Lighting and shaders can affect the result.
- **Silhouette.** After 4–8 minutes, a visible player within 20 blocks and with a clear line of sight can see a dark figure for 10 ticks. It has no name or skin.

Set `light.enabled` or `shadow.enabled` to `false` to disable an effect.

## Verification

Run the checks separately from the Maven build. From the project root on Linux or macOS with JDK 21 and Python 3, run the following commands.

```sh
mvn clean package dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
JAR=target/IExist-1.1.1.jar
CP="$JAR:$(cat target/classpath.txt)"
mkdir -p target/checks
javac -encoding UTF-8 -proc:none -cp "$CP" -d target/checks checks/Check.java
java -ea -cp "target/checks:$CP" exist.Check "$JAR"
python3 checks/combat.py
```

On a test server, join with three accounts and hide two. Check TAB, name tags, group chat, whispers, sign filters and cooldowns. Reconnect and restart to verify persistence. Set both light delays to 60 seconds before hiding a player, then walk past a torch after a minute. Restore one player with a correct guess and the other with `/exist stop`.

The plugin temporarily changes scoreboard teams and attempts to restore them afterward. Check compatibility with TAB, scoreboard and messaging plugins. Players may still recognize skins. Modified clients or console access can reveal identities.
