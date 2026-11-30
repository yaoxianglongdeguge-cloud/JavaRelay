package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.dipatcher.matcher;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchJob;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchResult;

import java.util.List;

public interface DriverMatcher {

    List<DriverMatchResult> match(List<DriverMatchJob> orders, List<DriverCandidate> drivers,
                                  double[][] weights);
}