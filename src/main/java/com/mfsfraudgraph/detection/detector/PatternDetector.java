package com.mfsfraudgraph.detection.detector;

import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;

import java.util.List;

/** Abstract detector from Figure 3. */
public abstract class PatternDetector {
    public abstract List<PatternMatch> detect(GraphSnapshot graph);
}
