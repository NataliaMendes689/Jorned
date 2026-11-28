using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;

namespace NETProjects.Models
{
    public class Calculator
    {
        public void Sum(double a, double b)
        {
            Console.WriteLine($"The sum of {a} and {b} is: {a + b}");
        }

        public void Subtract(double a, double b)
        {
            Console.WriteLine($"The subtraction of {a} and {b} is: {a - b}");
        }

        public void Multiply(double a, double b)
        {
            Console.WriteLine($"The multiplication of {a} and {b} is: {a * b}");
        }

        public void Divide(double a, double b)
        {
            if (b == 0)
            {
                Console.WriteLine("Error: Division by zero is not allowed.");
                return;
            }
            Console.WriteLine($"The division of {a} and {b} is: {a / b}");
        }

        public void Power(double a, double b)
        {
            double result = Math.Pow(a, b);
            Console.WriteLine($"The power of {a} raised to {b} is: {result}");
        }

        public void Sine(double angleInDegrees)
        {
            double angleInRadians = angleInDegrees * (Math.PI / 180);
            double result = Math.Sin(angleInRadians);
            Console.WriteLine($"The sine of {angleInDegrees} degrees is: {Math.Round(result, 4)}");
        }

        public void Cosine(double angleInDegrees)
        {
            double angleInRadians = angleInDegrees * (Math.PI / 180);
            double result = Math.Cos(angleInRadians);
            Console.WriteLine($"The cosine of {angleInDegrees} degrees is: {Math.Round(result, 4)}");
        }

        public void Tangent(double angleInDegrees)
        {
            double angleInRadians = angleInDegrees * (Math.PI / 180);
            double result = Math.Tan(angleInRadians);
            Console.WriteLine($"The tangent of {angleInDegrees} degrees is: {Math.Round(result, 4)}");
        }

        public void SquareRoot(double a)
        {
            if (a < 0)
            {
                Console.WriteLine("Error: Square root of a negative number is not defined.");
                return;
            }
            double result = Math.Sqrt(a);
            Console.WriteLine($"The square root of {a} is: {Math.Round(result, 4)}");
        }
    }
}