package johnseagull.jif;

import johnseagull.figManager.Fig.*;

public class Figs extends johnseagull.figManager.Figs {
    public BooleanFig firstTime = new BooleanFig("first_time","",true);
    public IntFig subsamplingFactor = new IntFig("subsampling","",4,0,255);
    public IntFig closeEnoughEncodingFactor = new IntFig("close_enough_encoding","",4,0,255);
    public IntFig maxRunLength = new IntFig("max_run_length","",255,0,255);
    public BooleanFig averagedSubsampling = new BooleanFig("average_subsampling","",true);
    public BooleanFig averagedCloseEnoughEncoding = new BooleanFig("average_close_enough_encoding","",true);
    public StringFig lastPath = new StringFig("path","","",Integer.MAX_VALUE);
}
