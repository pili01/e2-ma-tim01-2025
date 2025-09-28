package com.example.habittrackerrpg.utils;

import android.text.Editable;
import android.text.TextWatcher;

public class LambdaTextWatcher implements TextWatcher {

    private final OnTextChangedListener listener;

    public LambdaTextWatcher(OnTextChangedListener listener) {
        this.listener = listener;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {}

    @Override
    public void afterTextChanged(Editable s) {
        listener.onTextChanged(s.toString());
    }
}

