package greymerk.roguelike.test;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import greymerk.roguelike.config.ConfigurationProvider;

public class ConfigProviderTest extends MinecraftTest {

    private final ConfigurationProvider provider = new ConfigurationProvider() {};

    @Test
    public void listValuesAreParsed() {
        provider.Set("dimensionWL", "0, -1,7");

        assertEquals(Arrays.asList(0, -1, 7), provider.GetListInteger("dimensionWL", Arrays.asList(99)));
    }

    @Test
    public void missingKeyFallsBackToTheDefault() {
        assertEquals(Arrays.asList(0), provider.GetListInteger("notSet", Arrays.asList(0)));
    }

    /**
     * Regression test: an empty value used to parse into an empty list, which reads as "allow every dimension" for
     * the dimension white list.
     */
    @Test
    public void emptyValueFallsBackToTheDefault() {
        provider.Set("dimensionWL", "");

        List<Integer> value = provider.GetListInteger("dimensionWL", Arrays.asList(0));

        assertEquals(Arrays.asList(0), value);
    }

    @Test
    public void garbageValuesAreSkipped() {
        provider.Set("list", "1,notANumber,3");

        assertEquals(Arrays.asList(1, 3), provider.GetListInteger("list", Arrays.asList(42)));
    }

    @Test
    public void booleansAndNumbersStillWork() {
        provider.Set("flag", "yes");
        provider.Set("number", "12");

        assertEquals(true, provider.GetBoolean("flag", false));
        assertEquals(12, provider.GetInteger("number", 0));
    }
}
