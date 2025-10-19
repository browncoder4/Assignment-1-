package com.example.Assignment;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast; // For simple error messages

import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.objecthunter.exp4j.operator.Operator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvValues; // Corresponds to 'values' in XML
    private TextView tvAnswer; // Corresponds to 'Answer' in XML

    private StringBuilder currentInput = new StringBuilder();
    private boolean lastNumeric;
    private boolean lastDot;
    private boolean isRadians = true; // Default to radians for trig functions
    private boolean isSecondFunctionMode = false; // For the '2nd' button
    private double memoryValue = 0.0; // For M+, M-, MR, MC

    // Define custom operators for exp4j (e.g., for factorial)
    private static final Operator FACTORIAL = new Operator("!", 1, true, Operator.PRECEDENCE_POWER + 1) {
        @Override
        public double apply(double... args) {
            final long arg = (long) args[0];
            if (arg < 0 || arg > 20) { // Limit for reasonable calculation without overflow
                throw new IllegalArgumentException("Factorial argument must be non-negative and <= 20");
            }
            double result = 1.0;
            for (long i = 1; i <= arg; i++) {
                result *= i;
            }
            return result;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvValues = findViewById(R.id.values);
        tvAnswer = findViewById(R.id.Answer);

        // Initial state
        tvAnswer.setText("0");
        tvValues.setText("");

        // Set up 2nd button listener if it toggles other functions
        findViewById(R.id.btn_2nd).setOnClickListener(v -> toggleSecondFunctions());
    }

    // region Core Calculator Logic

    public void onDigitClick(View view) {
        Button button = (Button) view;
        // If the answer is showing, and we start typing a new number, clear everything
        if (!lastNumeric && !currentInput.toString().isEmpty() && !currentInput.toString().contains(tvAnswer.getText().toString()) && !tvAnswer.getText().toString().equals("0")) {
            // Heuristic: If we have a result and start typing a new number, clear it.
            if (currentInput.toString().isEmpty() || Character.isDigit(currentInput.charAt(currentInput.length() -1))) { // Clear if last input was a number or input is empty
                onClearClick(null);
            }
        }
        if (tvAnswer.getText().toString().equals("Error") || tvAnswer.getText().toString().equals("Infinity") || tvAnswer.getText().toString().equals("NaN")) {
            onClearClick(null); // Clear error state before new input
        }

        currentInput.append(button.getText());
        tvValues.setText(currentInput.toString());
        lastNumeric = true;
    }

    public void onDotClick(View view) {
        // Prevent multiple dots in a single number, or dot at start
        if (lastNumeric && !lastDot) {
            // Check if the last part of the input is already a number with a dot
            String inputStr = currentInput.toString();
            // Regex to find the last sequence of digits, potentially with a dot
            // Look for a number pattern (digits, optional dot, more digits)
            int lastOperatorIndex = Math.max(inputStr.lastIndexOf('+'), inputStr.lastIndexOf('-'));
            lastOperatorIndex = Math.max(lastOperatorIndex, inputStr.lastIndexOf('×'));
            lastOperatorIndex = Math.max(lastOperatorIndex, inputStr.lastIndexOf('÷'));
            lastOperatorIndex = Math.max(lastOperatorIndex, inputStr.lastIndexOf('%'));
            lastOperatorIndex = Math.max(lastOperatorIndex, inputStr.lastIndexOf('^'));
            lastOperatorIndex = Math.max(lastOperatorIndex, inputStr.lastIndexOf('('));
            lastOperatorIndex = Math.max(lastOperatorIndex, inputStr.lastIndexOf(')')); // After a closing bracket, it's a new context for dot

            String currentNumber = inputStr.substring(lastOperatorIndex + 1);
            if (!currentNumber.contains(".")) {
                currentInput.append(".");
                tvValues.setText(currentInput.toString());
                lastDot = true;
                lastNumeric = false; // Mark as not purely numeric, but ready for more digits
            }
        } else if (currentInput.length() == 0) {
            currentInput.append("0."); // Start with "0." if dot is the first input
            tvValues.setText(currentInput.toString());
            lastDot = true;
            lastNumeric = false;
        }
    }


    public void onClearClick(View view) {
        currentInput.setLength(0);
        tvValues.setText("");
        tvAnswer.setText("0");
        lastNumeric = false;
        lastDot = false;
        isSecondFunctionMode = false;
        // Optionally update "2nd" button appearance
        Button btn2nd = findViewById(R.id.btn_2nd);
        if (btn2nd != null) btn2nd.setBackgroundTint(getResources().getColor(R.color.dark_gray));
    }

    public void onDelClick(View view) { // If you add a DEL button to your layout
        if (currentInput.length() > 0) {
            currentInput.deleteCharAt(currentInput.length() - 1);
            tvValues.setText(currentInput.toString());
            if (currentInput.length() == 0) {
                onClearClick(null); // Go to AC state if input is empty
            } else {
                char lastChar = currentInput.charAt(currentInput.length() - 1);
                lastNumeric = Character.isDigit(lastChar) || lastChar == '.';
                lastDot = (lastChar == '.');
            }
        } else {
            onClearClick(null); // Clear result if input is already empty
        }
    }


    public void onOperatorClick(View view) {
        Button button = (Button) view;
        if (tvAnswer.getText().toString().equals("Error") || tvAnswer.getText().toString().equals("Infinity") || tvAnswer.getText().toString().equals("NaN")) {
            // If in error state, clear and start with the operator (e.g., if previous calculation resulted in error,
            // but user wants to start a new one like "-5")
            onClearClick(null);
        }

        if (currentInput.length() > 0) {
            char lastChar = currentInput.charAt(currentInput.length() - 1);

            // If the last character is an operator, replace it
            if (isOperator(lastChar) && !lastNumeric) {
                currentInput.deleteCharAt(currentInput.length() - 1);
            }
            // Append the new operator
            currentInput.append(button.getText());
        } else if (button.getText().toString().equals("-")) {
            // Allow unary minus at the start
            currentInput.append("-");
        } else if (!tvAnswer.getText().toString().equals("0") && !tvAnswer.getText().toString().isEmpty()) {
            // If currentInput is empty but there's a previous result, use it
            currentInput.append(tvAnswer.getText());
            currentInput.append(button.getText());
        } else {
            // Do nothing if trying to start with an operator other than minus
            Toast.makeText(this, "Cannot start with an operator (except minus)", Toast.LENGTH_SHORT).show();
            return;
        }

        tvValues.setText(currentInput.toString());
        lastNumeric = false;
        lastDot = false;
    }


    public void onPlusMinusClick(View view) {
        // Toggle sign of the last number or the entire current result
        if (currentInput.length() > 0 && lastNumeric) {
            // Find the last number in the current input
            String inputStr = currentInput.toString();
            // Regex to find a number at the end, potentiall