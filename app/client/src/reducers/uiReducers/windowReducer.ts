import { createImmerReducer } from "utils/ReducerUtils";
import { ReduxActionTypes } from "ee/constants/ReduxActionConstants";
import type { ReduxAction } from "actions/ReduxActionTypes";

export interface WindowDimensionsState {
  height: number;
  width: number;
}

const initialState: WindowDimensionsState = {
  height: window.innerHeight,
  width: window.innerWidth,
};

const windowReducer = createImmerReducer(initialState, {
  [ReduxActionTypes.UPDATE_WINDOW_DIMENSIONS]: (
    state: WindowDimensionsState,
    action: ReduxAction<{ height: number; width: number }>,
  ) => {
    state.height = action.payload.height;
    state.width = action.payload.width;
    return state;
  },
});

export default windowReducer;
